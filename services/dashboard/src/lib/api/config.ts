/**
 * Hosts dos serviços de backend via ECS Service Connect (produção) ou nome do
 * serviço no docker-compose (local) — mesmo esquema de nomes usado entre os
 * próprios serviços Java (specs/11-dashboard-spec.md, "Arquitetura"). Para rodar
 * o dashboard fora de container (`npm run dev` direto no host), sobrescreva via
 * `.env.local` apontando para `http://localhost:808X` (portas expostas no
 * docker-compose.yml).
 */
export const AUTH_SERVICE_URL = process.env.AUTH_SERVICE_URL ?? "http://auth-service:8080";
export const CAMERA_MANAGEMENT_SERVICE_URL =
  process.env.CAMERA_MANAGEMENT_SERVICE_URL ?? "http://camera-management-service:8080";
export const ANALYTICS_API_SERVICE_URL =
  process.env.ANALYTICS_API_SERVICE_URL ?? "http://analytics-api-service:8080";
export const CORRELATION_ENRICHMENT_SERVICE_URL =
  process.env.CORRELATION_ENRICHMENT_SERVICE_URL ?? "http://correlation-enrichment-service:8080";
export const ALERTING_SERVICE_URL = process.env.ALERTING_SERVICE_URL ?? "http://alerting-service:8080";
export const DEVICE_FLEET_SERVICE_URL = process.env.DEVICE_FLEET_SERVICE_URL ?? "http://device-fleet-service:8080";
export const AUDIT_COMPLIANCE_SERVICE_URL =
  process.env.AUDIT_COMPLIANCE_SERVICE_URL ?? "http://audit-compliance-service:8080";
