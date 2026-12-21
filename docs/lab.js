"use strict";
let model, before, shuffle, sequence, step, last, timer;
const probe = $("probe");
const choose = (id, names, value) => {
  $(id).replaceChildren(...names.map((name, i) => new Option(name, i)));
  $(id).value = value;
  $(id).onchange = draw;
};
choose(
  "h",
  Array.from({ length: 64 }, (_, i) => i),
  6,
);
choose(
  "j",
  bits(1).map((_, i) => 2 ** (9 - i)),
  9,
);
choose("k", labels, 3);
function resetLab() {
  pause();
  model = structuredClone(weights[0]);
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
$("mode").onchange = draw;
function predict() {
  if (!probe.validity.valid) {
    $("prediction").textContent = "Vul een geheel getal van 1 t/m 1023 in.";
    return;
  }
  const n = probe.valueAsNumber,
    f = forward(model, n),
    ref = forward(weights[500], n);
  $("prediction").innerHTML = `<strong>${n} → ${f.x.join("")} → ${display(n, f.k)}</strong>
  <div class="odds">${labels.map((v, k) => `<div class="${f.k === k ? "leading" : ""}">${v}<b>${f.p[k] < 0.0001 ? "<0,01" : fmt(f.p[k] * 100, 2)}%</b></div>`).join("")}</div>
  Volgens de spelregels · ${display(n, expected(n))} &nbsp; / &nbsp; Kotlin na 500 rondes · ${display(n, ref.k)}`;
}
probe.oninput = predict;
document.querySelectorAll("[data-probe]").forEach(
  (b) =>
    (b.onclick = () => {
      probe.value = b.dataset.probe;
      predict();
    }),
);
function paint(id, values, h, row) {
  const c = $(id),
    ctx = c.getContext("2d");
  const peak = Math.max(...values.flat().map(Math.abs)) || 1;
  ctx.clearRect(0, 0, c.width, c.height);
  values.forEach((xs, i) =>
    xs.forEach((v, j) => {
      ctx.fillStyle = v === 0 ? "#edf0ed" : v > 0 ? "#00675e" : "#c74424";
      ctx.globalAlpha = v === 0 ? 1 : 0.14 + 0.86 * Math.sqrt(Math.abs(v) / peak);
      ctx.fillRect(j * 20, i * 20, 19, 19);
    }),
  );
  ctx.globalAlpha = 1;
  ctx.strokeStyle = "#173239";
  ctx.lineWidth = 2;
  ctx.strokeRect(h * 20 + 1, 1, 18, c.height - 2);
  ctx.strokeStyle = "#ffa900";
  ctx.lineWidth = 4;
  ctx.strokeRect(h * 20 + 2, row * 20 + 2, 16, 16);
  c.onclick = (event) => {
    const rect = c.getBoundingClientRect();
    $("h").value = Math.floor(((event.clientX - rect.left) * 64) / rect.width);
    $(id === "left" ? "j" : "k").value = Math.floor(
      ((event.clientY - rect.top) * values.length) / rect.height,
    );
    draw();
  };
}
function draw() {
  predict();
  const h = +$("h").value,
    j = +$("j").value,
    k = +$("k").value;
  const delta = $("mode").value === "delta";
  const cell = (value, old) => (delta ? value - old : value);
  const left = bits(1).map((_, bit) => model.w1.map((row, i) => cell(row[bit], before.w1[i][bit])));
  const right = model.w2.map((row, i) => row.map((v, q) => cell(v, before.w2[i][q])));
  paint("left", left, h, j);
  paint("right", right, h, k);
  $("legend").innerHTML = delta
    ? "<b>Groen</b> gestegen · <em>rood</em> gedaald · grijs gelijk"
    : "<b>Groen</b> positief · <em>rood</em> negatief · grijs nul";
  $("legend").append(" · Donkerder betekent een grotere absolute waarde binnen dit beeld per matrix.");
  const line = (name, old, v) =>
    `<tr><th>${name}</th><td>${fmt(old, 6)}</td><td>${fmt(v, 6)}</td><td>${v === old ? "0" : (v > old ? "+" : "") + (Math.abs(v - old) < 0.000001 ? (v - old).toExponential(2) : fmt(v - old, 6))}</td></tr>`;
  $("numbers").innerHTML =
    `<table><thead><tr><th>Verbinding</th><th>Vóór</th><th>Nu</th><th>Verschil</th></tr></thead><tbody>
  ${line("W₁ · " + 2 ** (9 - j) + " → h" + h, before.w1[h][j], model.w1[h][j])}
  ${line("W₂ · h" + h + " → " + labels[k], before.w2[k][h], model.w2[k][h])}
  ${line("Bias h" + h, before.b1[h], model.b1[h])}
  ${line("Bias " + labels[k], before.b2[k], model.b2[k])}</tbody></table>`;
  $("round").textContent =
    `${Math.floor(step / 923)} / 500 rondes af · ${step.toLocaleString("nl-NL")} updates` +
    (last ? ` · Laatste voorbeeld ${last} → ${display(last, expected(last))}` : " · Beginstand");
  $("progress").value = step / 923;
  $("run").disabled = step >= 500 * 923;
  $("single").disabled = $("epoch").disabled = !!timer || $("run").disabled;
}
resetLab();
