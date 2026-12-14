/**
 * Catálogo oficial de las 10 clases EuroSAT en el mismo orden que el backend y el modelo ONNX.
 */
export const CLASS_LABELS_ES = {
  AnnualCrop: "Cultivo anual",
  Forest: "Bosque",
  HerbaceousVegetation: "Vegetación herbácea",
  Highway: "Autopista",
  Industrial: "Zona industrial",
  Pasture: "Pastizal",
  PermanentCrop: "Cultivo permanente",
  Residential: "Zona residencial",
  River: "Río",
  SeaLake: "Mar o lago",
};

export function getSpanishClassName(apiLabel) {
  return CLASS_LABELS_ES[apiLabel] || apiLabel;
}
