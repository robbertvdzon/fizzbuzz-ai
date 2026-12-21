"use strict";
let model, before, shuffle, sequence, step, last, timer;
const measurements = [];
function recordRound() {
  let test = 0, training = 0, loss = 0;
  for (let n = 1; n <= 1023; n++) {
    const f = forward(model, n);
    const target = expected(n);
    if (n <= 100) {
      if (f.k === target) test++;
    } else {
      if (f.k === target) training++;
      loss -= Math.log(f.p[target]);
    }
  }
  measurements.push({test, training: training * 100 / 923, loss: loss / 923});
}

function drawMeasurements() {
  const losses = measurements.map(m => m.loss);
  drawCurves("accuracy", [
    {name: "Training", values: measurements.map(m => m.training)},
    {name: "Test", values: measurements.map(m => m.test)}
  ], 100, "%");
  drawCurves("loss", [{name: "Gemiddelde loss", values: losses}], Math.ceil(Math.max(...losses)));
}

function resetLab() {
  pause();
  model = structuredClone(weights[0]);
  before = model;
  shuffle = trainingOrder();
  step = 0;
  last = null;
  measurements.length = 0;
  recordRound();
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
    if (step % 923 === 0) recordRound();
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
const examples = [23, 9, 10, 45, 37, 63, 85, 90];
const neurons = Array.from({ length: 64 }, (_, i) => i);

$("addExample").onsubmit = (event) => {
  event.preventDefault();
  const field = $("testNumber");
  const n = field.valueAsNumber;
  if (examples.includes(n)) {
    $("notice").textContent = `${n} staat al in de tabel. Kies een ander getal.`;
    field.select();
    return;
  }
  examples.push(n);
  predict();
  if (examples.length === 1024) {
    $("addExample").hidden = true;
    $("notice").textContent = "Alle 1024 getallen staan in de tabel.";
    return;
  }
  $("notice").textContent = `${n} staat nu onderaan de tabel.`;
  let next = n;
  do {
    next = (next + 1) % 1024;
  } while (examples.includes(next));
  field.value = next;
};

function stageTitle() {
  if (!step) return "Hoe doet het model het met willekeurige gewichten?";
  const rounds = Math.floor(step / 923);
  const updates = step % 923;
  const parts = [];
  if (rounds) parts.push(rounds === 1 ? "1 trainingsronde" : `${rounds} trainingsrondes`);
  if (updates) parts.push(updates === 1 ? "1 update" : `${updates} updates`);
  return `Hoe doet het model het na ${parts.join(" en ")}?`;
}

// Bouw de tabellen één keer zodat de scrollpositie tijdens het trainen behouden blijft.
function matrixCells(id, corner, columns, rows) {
  const table = $(id);
  const header = [corner, ...columns].map((name) => '<th scope="col">' + name + "</th>").join("");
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

const incoming = matrixCells("w1", "Bit ↓ / Neuron →", neurons, [512, 256, 128, 64, 32, 16, 8, 4, 2, 1, "Bias"]);
const outgoing = matrixCells("w2", "Uitkomst ↓ / Neuron →", [...neurons, "Bias"], labels);

function value(cell, current, old) {
  const text = fmt(current, 6);
  if (cell.textContent !== text) cell.textContent = text;
  const direction = current > old ? "rise" : current < old ? "fall" : "";
  if (cell.className !== direction) cell.className = direction;
}

function drawWeights() {
  for (const h of neurons) {
    model.w1[h].forEach((w, i) => value(incoming[i][h], w, before.w1[h][i]));
    value(incoming[10][h], model.b1[h], before.b1[h]);
    model.w2.forEach((row, k) => value(outgoing[k][h], row[h], before.w2[k][h]));
  }
  model.b2.forEach((b, k) => value(outgoing[k][64], b, before.b2[k]));
}

function predict() {
  let correct = 0;
  $("prediction").innerHTML = examples
    .map((n) => {
      const f = forward(model, n);
      const target = expected(n);
      const ok = f.k === target;
      if (ok) correct++;
      const chance = f.p[f.k] >= 0.99995 ? "&gt;99,99%" : fmt(f.p[f.k] * 100, 2) + "%";
      const source = n > 100 ? "Training" : n === 0 ? "Extra" : "";
      const tag = source ? `<span class="sample-source">${source}</span>` : "";
      return `<tr><th scope="row">${n}${tag}</th><td>${display(n, target)}</td>
      <td>${display(n, f.k)}</td>
      <td class="${ok ? "rise" : "fall"}">${ok ? "✓ Goed" : "× Fout"}</td>
      <td>${chance}</td></tr>`;
    })
    .join("");
  $("stage").textContent = stageTitle();
  let feedback = `${correct} van de ${examples.length} voorbeelden goed.`;
  if (step === 500 * 923) {
    let hits = 0;
    for (let n = 1; n <= 100; n++) {
      if (forward(model, n).k === expected(n)) hits++;
    }
    feedback += ` Op de hele testset (1 t/m 100) had het model ${hits} van de 100 goed.`;
  }
  $("feedback").textContent = feedback;
}
function draw() {
  predict();
  drawWeights();
  drawMeasurements();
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
