"use strict";
function explainModel() {
  const versions = Object.entries(weights);
  $("epochs").innerHTML = versions
    .map(([epoch, model]) => {
      let train = 0,
        test = 0;
      for (let n = 1; n <= 1023; n++) {
        if (forward(model, n).k !== expected(n)) continue;
        if (n <= 100) test++;
        else train++;
      }
      const bar = (v, group) =>
        `<div class="history ${group}"><div class="track"><i style="width:${v}%"></i></div><b>${fmt(v, 1)}%</b></div>`;
      return `<div class="pair"><b>Ronde ${epoch}</b><div>${bar((train / 923) * 100, "train")}${bar(test, "test")}</div></div>`;
    })
    .join("");
}
explainModel();

let previous;
function trainingChart(f) {
  const before = previous || f;
  const bars = f.p
    .map(
      (p, i) => `<div class="distribution ${i === 3 ? "goal" : ""}">
  <b>${labels[i]}</b><div class="track"><i style="width:${100 * p}%"></i><span style="left:${100 * before.p[i]}%"></span></div>
  <span>${fmt(100 * p, 2)}%</span></div>`,
    )
    .join("");
  $("progress105").innerHTML =
    `<strong>Stap ${count} · voorspelling ${display(105, f.k)} · doel FizzBuzz</strong>
  ${bars}<div class="loss">Loss ${previous ? fmt(-Math.log(before.p[3]), 4) + " → " : ""}${fmt(-Math.log(f.p[3]), 4)}</div>
  <div class="connections">
   <div>Laatste bit → neuron ${neuron}<b>${previous ? fmt(previous.inputWeight, 5) + " → " : ""}${fmt(demo.w1[neuron][9], 5)}</b></div>
   <div>Neuron ${neuron} → FizzBuzz<b>${previous ? fmt(previous.outputWeight, 5) + " → " : ""}${fmt(demo.w2[3][neuron], 5)}</b></div>
  </div>`;
}

let demo, count;
const initial = forward(weights[0], 105);
const neuron = winner(initial.a.map((v, i) => Math.abs(v * weights[0].w2[3][i])));
function update(commit) {
  const f = forward(demo, 105),
    h = neuron;
  const { error, slope } = gradients(demo, f, 3);
  const w = demo.w2[3][h],
    grad = error[3] * f.a[h],
    first = demo.w1[h][9];
  if (commit) {
    previous = { ...f, inputWeight: first, outputWeight: w };
    applyStep(demo, f, { error, slope }, 0.05);
    count++;
    update(false);
    return;
  }
  trainingChart(f);
  $("step").innerHTML =
    `<p><b>Stap ${count} · P(FizzBuzz) ${fmt(f.p[3] * 100, 3)}% · loss ${fmt(-Math.log(f.p[3]), 5)}</b></p>
    <p>Voor FizzBuzz is het doel 1, voor de andere drie klassen 0. De fout per uitgang is kans min doel.</p>
    <div class="math">Fouten [${error.map((v) => fmt(v)).join("  ")}]</div>
    <p><b>Uitvoergewicht W₂[3, ${h}]</b> · Vermenigvuldig de fout voor FizzBuzz met de activatie van neuron ${h}. Zo bereken je de helling voor dit gewicht.</p>
    <div class="math">${fmt(error[3])} × ${fmt(f.a[h])} = ${fmt(grad)}\nVolgende waarde ≈ ${fmt(w)} − 0,05 × (${fmt(grad)}) = ${fmt(w - 0.05 * grad)}</div>
    <p><b>Invoergewicht W₁[${h}, 9]</b> · Tel de vier fouten op, elk vermenigvuldigd met het oude gewicht van neuron ${h} naar die uitgang. Bij een inactief neuron wordt de helling nul. Vermenigvuldig met het laatste bit van 105, hier een 1.</p>
    <div class="math">Helling = ${fmt(slope[h])} × 1\nVolgende waarde ≈ ${fmt(first)} − 0,05 × (${fmt(slope[h])}) = ${fmt(first - 0.05 * slope[h])}</div>
    <p>Een bias volgt dezelfde regel met invoer 1. Klik om alle updates tegelijk door te voeren.</p>`;
}
function reset() {
  demo = structuredClone(weights[0]);
  previous = null;
  count = 0;
  update(false);
}
$("learn").onclick = () => update(true);
$("reset").onclick = reset;
reset();

// Een los experiment met identieke beginwaarden en een vaste volgorde.
function compareRates(rate) {
  const m = structuredClone(weights[0]);
  const examples = [105, 106, 108, 110];
  const averageLoss = () =>
    sum(examples.map(n => -Math.log(forward(m, n).p[expected(n)]))) / examples.length;
  const values = [averageLoss()];
  for (let round = 1; round <= 30; round++) {
    for (const n of examples) {
      const f = forward(m, n);
      applyStep(m, f, gradients(m, f, expected(n)), rate);
    }
    values.push(averageLoss());
  }
  return {name: "η " + String(rate).replace(".", ","), values};
}
const comparison = [0.001, 0.05, 0.5].map(compareRates);
drawCurves("rates", comparison, Math.ceil(Math.max(...comparison.flatMap(line => line.values))));
