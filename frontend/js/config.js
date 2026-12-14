/**
 * Configuración del cliente web TerraPuno.
 * Permite sobreescribir la URL base mediante `window.__TERRAPUNO_CONFIG__`
 * o `localStorage.getItem("terrapuno_api_base_url")`.
 */
export const CONFIG = {
  apiBaseUrl:
    window.__TERRAPUNO_CONFIG__?.apiBaseUrl ||
    window.localStorage.getItem("terrapuno_api_base_url") ||
    "http://127.0.0.1:8000/api/v1",
  maxFileSizeBytes: 10 * 1024 * 1024,
  allowedMimeTypes: [
    "image/png",
    "image/jpeg",
    "image/webp",
    "image/bmp",
    "image/tiff",
  ],
};
