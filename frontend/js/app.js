import { fetchHealth, fetchModelInfo, predictImage } from "./api.js";
import { CONFIG } from "./config.js";
import { EXAMPLE_IMAGES } from "./examples.js";
import {
  formatBytes,
  renderHealthStatus,
  renderModelInfoModal,
  renderPredictionResult,
} from "./ui.js";

const dom = {
  healthBadge: document.getElementById("healthBadge"),
  healthText: document.getElementById("healthText"),
  modelInfoBtn: document.getElementById("modelInfoBtn"),
  modelModal: document.getElementById("modelModal"),
  closeModalBtn: document.getElementById("closeModalBtn"),
  modelModalBody: document.getElementById("modelModalBody"),
  dropZone: document.getElementById("dropZone"),
  dropZonePrompt: document.getElementById("dropZonePrompt"),
  fileInput: document.getElementById("fileInput"),
  previewWrapper: document.getElementById("previewWrapper"),
  previewImage: document.getElementById("previewImage"),
  fileNameLabel: document.getElementById("fileNameLabel"),
  fileSizeLabel: document.getElementById("fileSizeLabel"),
  errorAlert: document.getElementById("errorAlert"),
  classifyBtn: document.getElementById("classifyBtn"),
  classifyBtnSpinner: document.getElementById("classifyBtnSpinner"),
  classifyBtnText: document.getElementById("classifyBtnText"),
  replaceBtn: document.getElementById("replaceBtn"),
  clearBtn: document.getElementById("clearBtn"),
  exampleSelect: document.getElementById("exampleSelect"),
  loadExampleBtn: document.getElementById("loadExampleBtn"),
  emptyState: document.getElementById("emptyState"),
  resultsContent: document.getElementById("resultsContent"),
  analyzedImage: document.getElementById("analyzedImage"),
  predictedClassEs: document.getElementById("predictedClassEs"),
  predictedClassApi: document.getElementById("predictedClassApi"),
  predictedIndex: document.getElementById("predictedIndex"),
  confidenceValue: document.getElementById("confidenceValue"),
  inferenceTimeValue: document.getElementById("inferenceTimeValue"),
  modelVersionValue: document.getElementById("modelVersionValue"),
  probabilitiesList: document.getElementById("probabilitiesList"),
};

const state = {
  selectedFile: null,
  previewUrl: null,
  isSubmitting: false,
};

function showError(message) {
  dom.errorAlert.textContent = message;
  dom.errorAlert.classList.remove("hidden");
}

function clearError() {
  dom.errorAlert.textContent = "";
  dom.errorAlert.classList.add("hidden");
}

function populateExamples() {
  for (const ex of EXAMPLE_IMAGES) {
    const opt = document.createElement("option");
    opt.value = ex.id;
    opt.textContent = `${ex.label} — ${ex.location}`;
    dom.exampleSelect.appendChild(opt);
  }
}

async function loadExampleById(exampleId) {
  const example = EXAMPLE_IMAGES.find((item) => item.id === exampleId);
  if (!example) return;
  clearError();
  try {
    const response = await fetch(example.path);
    if (!response.ok) {
      throw new Error("No se pudo cargar la imagen de ejemplo.");
    }
    const blob = await response.blob();
    const file = new File([blob], example.filename, {
      type: blob.type || "image/png",
    });
    handleFileSelection(file);
  } catch (error) {
    showError(
      error instanceof Error
        ? error.message
        : "Error al cargar la imagen de ejemplo."
    );
  }
}

function setSubmitting(submitting) {
  state.isSubmitting = submitting;
  dom.classifyBtn.disabled = submitting || !state.selectedFile;
  dom.replaceBtn.disabled = submitting;
  dom.clearBtn.disabled = submitting;
  dom.loadExampleBtn.disabled = submitting || !dom.exampleSelect.value;
  dom.exampleSelect.disabled = submitting;
  dom.classifyBtnSpinner.classList.toggle("hidden", !submitting);
  dom.classifyBtnText.textContent = submitting
    ? "Clasificando..."
    : "Clasificar imagen";
}

function validateClientFile(file) {
  if (!file) {
    return "No se seleccionó ningún archivo.";
  }
  if (file.size === 0) {
    return "El archivo seleccionado está vacío.";
  }
  if (file.size > CONFIG.maxFileSizeBytes) {
    const maxMb = (CONFIG.maxFileSizeBytes / (1024 * 1024)).toFixed(0);
    return `El archivo supera el límite permitido de ${maxMb} MB.`;
  }
  if (file.type && !CONFIG.allowedMimeTypes.includes(file.type)) {
    return "Formato no admitido. Selecciona una imagen PNG, JPEG, WEBP, BMP o TIFF.";
  }
  return null;
}

function handleFileSelection(file) {
  clearError();
  const validationError = validateClientFile(file);
  if (validationError) {
    showError(validationError);
    return;
  }

  if (state.previewUrl) {
    URL.revokeObjectURL(state.previewUrl);
  }

  state.selectedFile = file;
  state.previewUrl = URL.createObjectURL(file);

  dom.previewImage.src = state.previewUrl;
  dom.fileNameLabel.textContent = file.name;
  dom.fileSizeLabel.textContent = `(${formatBytes(file.size)})`;

  dom.dropZonePrompt.classList.add("hidden");
  dom.previewWrapper.classList.remove("hidden");
  dom.replaceBtn.classList.remove("hidden");
  dom.clearBtn.classList.remove("hidden");
  dom.classifyBtn.disabled = false;
}

function resetAll() {
  clearError();
  if (state.previewUrl) {
    URL.revokeObjectURL(state.previewUrl);
    state.previewUrl = null;
  }
  state.selectedFile = null;
  dom.fileInput.value = "";
  dom.exampleSelect.value = "";
  dom.loadExampleBtn.disabled = true;
  dom.previewImage.removeAttribute("src");

  dom.dropZonePrompt.classList.remove("hidden");
  dom.previewWrapper.classList.add("hidden");
  dom.replaceBtn.classList.add("hidden");
  dom.clearBtn.classList.add("hidden");
  dom.classifyBtn.disabled = true;

  dom.resultsContent.classList.add("hidden");
  dom.emptyState.classList.remove("hidden");
}

async function checkApiHealth() {
  try {
    const health = await fetchHealth();
    if (health.model_loaded) {
      renderHealthStatus(dom.healthBadge, dom.healthText, {
        ok: true,
        message: "API activa · Modelo listo",
      });
    } else {
      renderHealthStatus(dom.healthBadge, dom.healthText, {
        ok: false,
        message: "API activa · Modelo no cargado",
      });
    }
  } catch {
    renderHealthStatus(dom.healthBadge, dom.healthText, {
      ok: false,
      message: "API no disponible",
    });
  }
}

function wireEvents() {
  dom.dropZone.addEventListener("click", () => {
    if (!state.isSubmitting) dom.fileInput.click();
  });

  dom.dropZone.addEventListener("keydown", (event) => {
    if ((event.key === "Enter" || event.key === " ") && !state.isSubmitting) {
      event.preventDefault();
      dom.fileInput.click();
    }
  });

  dom.replaceBtn.addEventListener("click", () => {
    if (!state.isSubmitting) dom.fileInput.click();
  });

  dom.clearBtn.addEventListener("click", () => {
    if (!state.isSubmitting) resetAll();
  });

  dom.exampleSelect.addEventListener("change", () => {
    dom.loadExampleBtn.disabled = state.isSubmitting || !dom.exampleSelect.value;
  });

  dom.loadExampleBtn.addEventListener("click", () => {
    if (!state.isSubmitting && dom.exampleSelect.value) {
      loadExampleById(dom.exampleSelect.value);
    }
  });

  dom.fileInput.addEventListener("change", (event) => {
    const file = event.target.files?.[0];
    if (file) handleFileSelection(file);
  });

  dom.dropZone.addEventListener("dragover", (event) => {
    event.preventDefault();
    dom.dropZone.classList.add("drag-over");
  });

  dom.dropZone.addEventListener("dragleave", () => {
    dom.dropZone.classList.remove("drag-over");
  });

  dom.dropZone.addEventListener("drop", (event) => {
    event.preventDefault();
    dom.dropZone.classList.remove("drag-over");
    if (state.isSubmitting) return;
    const file = event.dataTransfer?.files?.[0];
    if (file) handleFileSelection(file);
  });

  dom.classifyBtn.addEventListener("click", async () => {
    if (!state.selectedFile || state.isSubmitting) return;
    clearError();
    setSubmitting(true);

    try {
      const result = await predictImage(state.selectedFile);
      renderPredictionResult(dom, result, state.previewUrl);
    } catch (error) {
      showError(
        error instanceof Error
          ? error.message
          : "No se pudo conectar con la API de clasificación."
      );
    } finally {
      setSubmitting(false);
    }
  });

  dom.modelInfoBtn.addEventListener("click", async () => {
    dom.modelModalBody.innerHTML = "<p>Cargando metadatos...</p>";
    dom.modelModal.showModal();
    try {
      const info = await fetchModelInfo();
      renderModelInfoModal(dom.modelModalBody, info);
    } catch (error) {
      dom.modelModalBody.innerHTML = `<p class="alert-error">${
        error instanceof Error
          ? error.message
          : "No se pudieron obtener los metadatos del modelo."
      }</p>`;
    }
  });

  dom.closeModalBtn.addEventListener("click", () => {
    dom.modelModal.close();
  });

  dom.modelModal.addEventListener("click", (event) => {
    if (event.target === dom.modelModal) {
      dom.modelModal.close();
    }
  });
}

populateExamples();
wireEvents();
checkApiHealth();
