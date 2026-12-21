"use strict";
let model, before, shuffle, sequence, step, last, timer;
function resetLab() {
  pause();
  model = structuredClone(weights[0]);
  const fixed = $("init").value === "fixed";
  if (fixed) {
    for (const row of [...model.w1, ...model.w2, model.b1, model.b2]) row.fill(0.01);
  }
  $("initNote").textContent = fixed
    ? "Alle gewichten en biases beginnen op 0,01. De 64 neuronen krijgen daardoor steeds dezelfde updates. Kijk in W₁ hoe alle rijen gelijk blijven, ook als de getallen veranderen."
    : "De gewichten beginnen met verschillende willekeurige waarden. Alle biases beginnen op nul. Met dezelfde startwaarden kun je de proef herhalen.";
  startPredictions = examples.map((n) => forward(model, n).k);
  before = model;
  shuffle = trainingOrder();
  step = 0;
  last = null;
  draw();
}
function train(amount) {
  before = structuredClone(model);
  for (let i = 0; i < amount && step < 500 * 923; i++) {
    const index = step % 923;
    if (index === 0) sequence = shuffle();
    const n = sequence[index],
      f = forward(model, n);
    applyStep(model, f, gradients(model, f, expected(n)), 0.05 / (1 + 0.005 * Math.floor(step / 923)));
    last = n;
    step++;
  }
  if (step === 500 * 923) pause();
  draw();
}
function finishRound() {
  train(923 - (step % 923));
}
function pause() {
  clearInterval(timer);
  timer = null;
  $("run").textContent = "Start training";
}
$("run").onclick = () => {
  if (timer) {
    pause();
    draw();
    return;
  }
  $("run").textContent = "Pauzeer";
  timer = setInterval(finishRound, 100);
  finishRound();
};
$("clear").onclick = resetLab;
$("single").onclick = () => train(1);
$("epoch").onclick = finishRound;
const examples = [23, 9, 10, 45];
const neurons = Array.from({ length: 64 }, (_, i) => i);
let startPredictions;
$("init").onchange = resetLab;

// Bouw de tabellen één keer zodat de scrollpositie tijdens het trainen behouden blijft.
function matrixCells(id, columns, rows) {
  const table = $(id);
  const header = ["Neuron", ...columns].map((name) => '<th scope="col">' + name + "</th>").join("");
  table.innerHTML =
    "<thead><tr>" +
    header +
    "</tr></thead><tbody>" +
    rows
      .map(
        (name) =>
          '<tr><th scope="row">' + name + "</th>" + "<td></td>".repeat(columns.length) + "</tr>",
      )
      .join("") +
    "</tbody>";
  return Array.from(table.tBodies[0].rows, (row) => Array.from(row.cells).slice(1));
}

const incoming = matrixCells("w1", [512, 256, 128, 64, 32, 16, 8, 4, 2, 1, "Bias"], neurons);
const outgoing = matrixCells("w2", labels, [...neurons, "Bias"]);

function value(cell, current, old) {
  const text = fmt(current, 6);
  if (cell.textContent !== text) cell.textContent = text;
  const direction = current > old ? "rise" : current < old ? "fall" : "";
  if (cell.className !== direction) cell.className = direction;
}

function drawWeights() {
  for (const h of neurons) {
    model.w1[h].forEach((w, i) => value(incoming[h][i], w, before.w1[h][i]));
    value(incoming[h][10], model.b1[h], before.b1[h]);
    // W₂ staat gedraaid zodat de lezer bij beide matrices dezelfde rijnummers kan volgen.
    model.w2.forEach((row, k) => value(outgoing[h][k], row[h], before.w2[k][h]));
  }
  model.b2.forEach((b, k) => value(outgoing[64][k], b, before.b2[k]));
}

function predict() {
  let correct = 0;
  $("prediction").innerHTML = examples
    .map((n) => {
      const f = forward(model, n);
      const target = expected(n);
      const ok = f.k === target;
      if (ok) correct++;
      const chance = ok ? fmt(f.p[f.k] * 100, 2) + "%" : "—";
      return `<tr><th scope="row">${n}</th><td>${display(n, target)}</td>
      <td>${display(n, f.k)}</td>
      <td class="${ok ? "rise" : "fall"}">${ok ? "✓ Goed" : "× Fout"}</td>
      <td>${chance}</td></tr>`;
    })
    .join("");
  $("stage").textContent =
    step === 0
      ? "Vóór de training · " + ($("init").value === "fixed" ? "alles op 0,01" : "willekeurige gewichten")
      : step === 500 * 923
        ? "Na 500 rondes · training afgerond"
        : timer
          ? "Tijdens de training"
          : "Tussenstand · training gepauzeerd";
  if (step === 500 * 923) {
    let hits = 0;
    for (let n = 1; n <= 100; n++) {
      if (forward(model, n).k === expected(n)) hits++;
    }
    $("feedback").textContent =
      `${correct} van de 4 voorbeelden goed. Op de hele testset (1 t/m 100) had het model ${hits} van de 100 goed.`;
    return;
  }
  $("feedback").textContent =
    `${correct} van de 4 goed. ` +
    (step === 0
      ? $("init").value === "fixed"
        ? "Alle vier de uitkomsten krijgen 25%. Bij gelijke kansen kiest de code de eerste uitkomst, dus het getal zelf."
        : "Deze eerste voorspellingen zijn gebaseerd op toeval."
      : "Bij de start voorspelde het netwerk voor deze getallen achtereenvolgens " +
        examples.map((n, i) => display(n, startPredictions[i])).join(", ") +
        ".");
}
function draw() {
  predict();
  drawWeights();
  $("round").textContent =
    `${Math.floor(step / 923)} van 500 rondes · ${step.toLocaleString("nl-NL")} updates` +
    (last
      ? ` · Laatste trainingsvoorbeeld ${last} → ${display(last, expected(last))}`
      : " · Nog niet getraind");
  $("progress").value = step / 923;
  $("run").disabled = step >= 500 * 923;
  $("run").textContent = timer
    ? "Pauzeer"
    : $("run").disabled
      ? "Afgerond"
      : step
        ? "Ga verder"
        : "Start training";
  $("single").disabled = $("epoch").disabled = !!timer || $("run").disabled;
}
resetLab();
const playback = $("bediening");
new ResizeObserver(() => {
  document.body.style.setProperty("--offset", playback.offsetHeight + "px");
}).observe(playback);
