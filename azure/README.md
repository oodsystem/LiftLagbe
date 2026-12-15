# Azure infrastructure preparation

No Azure resources are created by this phase.

The [main.bicep](main.bicep) template provides a starting infrastructure description
for a resource group, Container Registry, Log Analytics, Container Apps environment,
and PostgreSQL Flexible Server.

When Azure CLI and Bicep are available, validate without deploying:

```powershell
az bicep build --file main.bicep
```

The template intentionally excludes secrets and image credentials.
Supply passwords and deployment values through the Azure CLI or a secure parameter source.
