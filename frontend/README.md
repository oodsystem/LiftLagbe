# LiftLagbe frontend

React and TypeScript frontend built with Vite.

## Development

```powershell
Set-Location C:\Users\smmah\projects\LiftLagbe\frontend
Copy-Item .env.example .env
npm install
npm run dev
```

The development server runs at `http://localhost:3000`.

## Structure

- `src/components`: reusable UI components
- `src/pages`: public and role-based pages
- `src/layouts`: public and authenticated layouts
- `src/routes`: protected routing
- `src/services`: typed HTTP clients
- `src/contexts`: authentication state
- `src/types`: API and domain types

Copy `.env.example` before running the frontend. The default configuration points all API clients to the API Gateway on port `8080`.
