package com.example.triduofit.family

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val JOB_ID = 7105
private const val KEY_ALIAS = "heavyfit.device"
private val sender = Mutex()

private fun key(): SecretKey {
    val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
    generator.init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
    return generator.generateKey()
}

internal class WorkoutSync(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("heavyfit.sync", Context.MODE_PRIVATE)
    private val dao by lazy { FamilyDatabase.get(app).dao() }
    private val scheduler get() = app.getSystemService(JobScheduler::class.java)
    val nickname get() = prefs.getString("nickname", null)
    val server get() = prefs.getString("server", null).orEmpty()
    private val member get() = prefs.getString("member", null)
    private val scope get() = member?.let { id -> server.takeIf { it.isNotBlank() }?.let { "$it|$id" } }
    val activeScope get() = scope?.takeIf { prefs.getBoolean("enabled", false) }
    val lastSent get() = prefs.getLong("lastSent", 0)
    val message get() = prefs.getString("message", null)
    suspend fun pending() = scope?.let { dao.pending(it) }.orEmpty()

    // Server configuration survives unlinking. Credentials and queued sessions never move to a new origin.
    fun configure(value: String, confirmUnlink: Boolean = false) {
        val origin = serverOrigin(value)
        if (origin == server) return
        check(member == null || confirmUnlink)
        prefs.edit().clear().putString("server", origin).apply()
        scheduler.cancel(JOB_ID)
    }

    fun associate(pairing: Pairing, name: String) {
        // Keep the current site and credentials until the new invitation is accepted.
        require(pairing.server == serverOrigin(pairing.server))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        cipher.updateAAD("${pairing.server}|${pairing.member}".toByteArray())
        val token = SyncApi(pairing.server).enroll(pairing, name)
        val sealed = cipher.iv + cipher.doFinal(token.toByteArray())
        check(prefs.edit().clear().putString("server", pairing.server).putString("member", pairing.member)
            .putString("nickname", pairing.nickname).putString("token", Base64.encodeToString(sealed, Base64.NO_WRAP))
            .putBoolean("enabled", true).commit())
        schedule()
    }

    private fun token(scope: String): String {
        val sealed = Base64.decode(checkNotNull(prefs.getString("token", null)), Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, sealed, 0, 12))
        cipher.updateAAD(scope.toByteArray())
        return String(cipher.doFinal(sealed, 12, sealed.size - 12), Charsets.UTF_8)
    }

    fun approve(code: String) {
        val account = checkNotNull(scope)
        SyncApi(account.substringBefore('|')).approve(code, token(account))
    }

    fun enable(enabled: Boolean) {
        prefs.edit().putBoolean("enabled", enabled).apply()
        if (enabled) schedule() else scheduler.cancel(JOB_ID)
    }

    fun unlink() {
        prefs.edit().clear().putString("server", server).apply()
        scheduler.cancel(JOB_ID)
    }

    fun schedule() {
        if (activeScope == null) return
        // Saving a local workout must succeed even if Android temporarily refuses a job.
        try {
            val job = JobInfo.Builder(JOB_ID, ComponentName(app, WorkoutSyncJob::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true)
                .setBackoffCriteria(30000, JobInfo.BACKOFF_POLICY_EXPONENTIAL).build()
            check(scheduler.schedule(job) == JobScheduler.RESULT_SUCCESS)
        } catch (_: RuntimeException) {
            prefs.edit().putString("message", "Envoi différé. Réessaie depuis la synchronisation.").apply()
        }
    }

    suspend fun send(): Boolean = sender.withLock {
        val account = activeScope ?: return@withLock false
        val api = SyncApi(account.substringBefore('|'))
        val owner = account.substringAfter('|')
        val items = dao.pending(account)
        if (items.isEmpty()) return@withLock false
        val credential = try { token(account) } catch (_: Exception) {
            if (account == activeScope) prefs.edit().putString("message", "Associe à nouveau ce téléphone.").apply()
            return@withLock false
        }
        for (item in items) {
            currentCoroutineContext().ensureActive()
            if (account != activeScope) return@withLock false
            try {
                api.upload(item, owner, credential)
                dao.acknowledge(account, item.id)
                if (account == activeScope) prefs.edit().putLong("lastSent", System.currentTimeMillis()).remove("message").apply()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (account != activeScope) return@withLock false
                when ((e as? HttpFailure)?.status) {
                    400, 409, 413, 422 -> dao.failed(account, item.id, "Séance refusée. Vérifie la date et les données de la séance.")
                    401, 403 -> {
                        prefs.edit().putString("message", "Accès révoqué. Associe à nouveau ce téléphone.").apply()
                        return@withLock false
                    }
                    else -> {
                        prefs.edit().putString("message", "Serveur indisponible. Nouvel essai automatique.").apply()
                        return@withLock true
                    }
                }
            }
        }
        false
    }
}

class WorkoutSyncJob : JobService() {
    private var running: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        running = CoroutineScope(Dispatchers.Main).launch {
            val retry = try {
                withContext(Dispatchers.IO) { WorkoutSync(applicationContext).send() }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { true }
            jobFinished(params, retry)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        running?.cancel()
        return true
    }
}
