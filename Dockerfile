# syntax=docker/dockerfile:1
FROM mcr.microsoft.com/dotnet/sdk:10.0.403-noble AS build
WORKDIR /source
COPY global.json NuGet.Config ./
COPY src/HeavyFit.Contracts/ src/HeavyFit.Contracts/
COPY src/HeavyFit.Core/ src/HeavyFit.Core/
COPY src/Web/ src/Web/
RUN dotnet restore src/Web/HeavyFit.Web.csproj
RUN dotnet publish src/Web/HeavyFit.Web.csproj -c Release -o /publish --no-restore /p:UseAppHost=false
RUN mkdir -p /data/media /data/backups && chmod 700 /data

FROM mcr.microsoft.com/dotnet/aspnet:10.0.14-noble-chiseled-extra
WORKDIR /app
COPY --from=build --chown=app:app /data /data
COPY --from=build /publish ./
ARG REVISION
LABEL org.opencontainers.image.source="https://github.com/chouteau/familyfit" \
      org.opencontainers.image.revision=$REVISION
ENV ASPNETCORE_HTTP_PORTS=8080 \
    ASPNETCORE_ENVIRONMENT=Production \
    HEAVYFIT_DATA_DIRECTORY=/data \
    HEAVYFIT_REVISION=$REVISION \
    DOTNET_EnableDiagnostics=0
USER app
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 CMD ["dotnet", "HeavyFit.Web.dll", "--healthcheck"]
ENTRYPOINT ["dotnet", "HeavyFit.Web.dll"]
