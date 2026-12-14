import { getSpanishClassName } from "./classes.js";

export function formatBytes(bytes) {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export function renderHealthStatus(badgeEl, textEl, { ok, message }) {
  badgeEl.classList.remove("status-checking", "status-ok", "status-error");
  badgeEl.classList.add(ok ? "status-ok" : "status-error");
  textEl.textContent = message;
}

export function renderPredictionResult(elements, data, previewDataUrl) {
  const {
    emptyState,
    resultsContent,
    analyzedImage,
    predictedClassEs,
    predictedClassApi,
    predictedIndex,
    confidenceValue,
    inferenceTimeValue,
    modelVersionValue,
    probabilitiesList,
  } = elements;

  emptyState.classList.add("hidden");
  resultsContent.classList.remove("hidden");

  analyzedImage.src = previewDataUrl;
  predictedClassEs.textContent =
    data.predicted_class_es || getSpanishClassName(data.predicted_class);
  predictedClassApi.textContent = data.predicted_class;
  predictedIndex.textContent = String(data.class_index);
  confidenceValue.textContent = `${(data.confidence * 100).toFixed(2)} %`;
  inferenceTimeValue.textContent = `${Number(data.inference_time_ms).toFixed(2)} ms`;
  modelVersionValue.textContent = data.model_version;

  const sortedEntries = Object.entries(data.probabilities).sort(
    ([, a], [, b]) => b - a
  );

  probabilitiesList.innerHTML = "";
  for (const [label, prob] of sortedEntries) {
    const pct = (prob * 100).toFixed(2);
    const li = document.createElement("li");
    li.className = `prob-item${label === data.predicted_class ? " is-top" : ""}`;

    const nameDiv = document.createElement("div");
    nameDiv.className = "prob-name";
    const esSpan = document.createElement("span");
    esSpan.textContent = getSpanishClassName(label);
    const apiSmall = document.createElement("small");
    apiSmall.textContent = label;
    nameDiv.append(esSpan, apiSmall);

    const track = document.createElement("div");
    track.className = "prob-bar-track";
    const fill = document.createElement("div");
    fill.className = "prob-bar-fill";
    fill.style.width = `${Math.max(0, Math.min(100, prob * 100)).toFixed(2)}%`;
    track.appendChild(fill);

    const pctSpan = document.createElement("span");
    pctSpan.className = "prob-pct";
    pctSpan.textContent = `${pct}%`;

    li.append(nameDiv, track, pctSpan);
    probabilitiesList.appendChild(li);
  }
}

export function renderModelInfoModal(containerEl, info) {
  const valAcc =
    info.validation_metrics?.val_accuracy != null
      ? `${(info.validation_metrics.val_accuracy * 100).toFixed(2)} %`
      : "No disponible";
  const valF1 =
    info.validation_metrics?.val_f1_macro != null
      ? info.validation_metrics.val_f1_macro.toFixed(4)
      : "No disponible";

  const classesFormatted = info.classes
    .map((cls, idx) => `${idx}: ${getSpanishClassName(cls)} (${cls})`)
    .join("<br />");

  containerEl.innerHTML = `
    <dl class="modal-dl">
      <dt>Modelo</dt>
      <dd><code>${info.model_name}</code></dd>
      <dt>Arquitectura</dt>
      <dd>${info.architecture}</dd>
      <dt>Entrada</dt>
      <dd>${info.input_size.join(" × ")} px · ${info.input_channels} canales (RGB)</dd>
      <dt>Tensores ONNX</dt>
      <dd><code>${info.input_tensor_name}</code> → <code>${info.output_tensor_name}</code></dd>
      <dt>Validación (Acc / F1)</dt>
      <dd>${valAcc} / ${valF1} <br /><small>${info.validation_metrics?.note || ""}</small></dd>
      <dt>Clases (${info.classes.length})</dt>
      <dd>${classesFormatted}</dd>
    </dl>
  `;
}
