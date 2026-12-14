import { CONFIG } from "./config.js";

/**
 * Normaliza errores HTTP de FastAPI `{detail: {code, message}}` o de red.
 */
async function parseErrorResponse(response) {
  try {
    const data = await response.json();
    if (data?.detail?.message) {
      return data.detail.message;
    }
    if (typeof data?.detail === "string") {
      return data.detail;
    }
  } catch {
    // Respuesta no JSON
  }
  return `Error del servidor (HTTP ${response.status}).`;
}

export async function fetchHealth() {
  const response = await fetch(`${CONFIG.apiBaseUrl}/health`, {
    method: "GET",
  });
  if (!response.ok) {
    throw new Error(await parseErrorResponse(response));
  }
  return response.json();
}

export async function fetchModelInfo() {
  const response = await fetch(`${CONFIG.apiBaseUrl}/model/info`, {
    method: "GET",
  });
  if (!response.ok) {
    throw new Error(await parseErrorResponse(response));
  }
  return response.json();
}

export async function predictImage(file) {
  const formData = new FormData();
  formData.append("file", file);

  // No fijar Content-Type manualmente: el navegador añade el boundary multipart
  const response = await fetch(`${CONFIG.apiBaseUrl}/predict`, {
    method: "POST",
    body: formData,
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response));
  }
  return response.json();
}
