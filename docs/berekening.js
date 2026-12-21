"use strict";

const model = weights[500];
const { x, z, a, s, e, p, k } = forward(model, 45);
const neuron = 6;
const fizzbuzz = labels.indexOf("FizzBuzz");
const powers = x.map((_, i) => 2 ** (9 - i));
const number = (v) => fmt(v, 4);
const precise = (v) => v < 0.000001 ? v.toExponential(3).replace(".", ",") : fmt(v, 7);
const cell = (v, style = "") => `<td class="${style}">${number(v)}</td>`;
$("bits").innerHTML = x.map((bit, i) =>
  `<span class="${bit ? "on" : ""}">${powers[i]}<b>${bit}</b></span>`).join("");

const active = model.w1[neuron].filter((_, i) => x[i]);
const expression = active.map((v, i) =>
  (v < 0 ? "− " : i ? "+ " : "") + number(Math.abs(v))).join(" ");
$("addition").textContent = expression + " ≈ " + number(sum(active));
$("activation").textContent =
  `${number(sum(active))} + ${number(model.b1[neuron])} ≈ ${number(z[neuron])} → ReLU → ${number(a[neuron])}`;
const weight = model.w2[fizzbuzz][neuron];
$("contribution").textContent =
  `${number(a[neuron])} × ${number(weight)} ≈ ${number(a[neuron] * weight)}`;

// Eén kolom per neuron. In het model zelf is W₁ per neuron opgeslagen.
function matrixRow(name, values, style = "") {
  const cells = values.map((v, h) => cell(v, h === neuron ? "selected" : style));
  return `<tr><th scope="row">${name}</th>${cells.join("")}</tr>`;
}
const rows = [
  ...powers.map((power, i) => matrixRow("W₁ · " + power, model.w1.map(row => row[i]), x[i] ? "bit" : "")),
  matrixRow("Bias", model.b1),
  matrixRow("Som + bias", z),
  matrixRow("ReLU", a, "output"),
  ...model.w2.map((row, i) => matrixRow("W₂ · " + labels[i], row, "output")),
  ...model.w2.map((row, i) => matrixRow("Bijdrage · " + labels[i], row.map((w, h) => w * a[h]))),
];
const headings = a.map((_, h) => `<th scope="col" class="${h === neuron ? "selected" : ""}">${h}</th>`);
$("full").innerHTML = `<thead><tr><th>Neuron →</th>${headings.join("")}</tr></thead>
  <tbody>${rows.join("")}</tbody>`;
const sums = model.w2.map(row => dot(row, a));
$("totals").textContent =
  `Van de 64 neuronen geven er ${a.filter(v => v > 0).length} een positieve waarde door. Voor FizzBuzz tellen hun bijdragen op tot ${number(sums[fizzbuzz])}. Met de bias van ${number(model.b2[fizzbuzz])} komt de score op ${number(s[fizzbuzz])}.`;

$("scores").innerHTML = `<thead><tr><th>Uitkomst</th><th>Bijdragen</th><th>Bias</th><th>Score</th><th>Verschil</th>
  <th>e<sup>verschil</sup></th><th>Kans</th></tr></thead><tbody>${labels.map((label, i) =>
    `<tr class="${i === k ? "winner" : ""}"><th scope="row">${label}</th>
    ${cell(sums[i])}${cell(model.b2[i])}${cell(s[i])}${cell(s[i] - s[k])}<td>${precise(e[i])}</td><td>${precise(p[i] * 100)}%</td></tr>`
  ).join("")}</tbody>`;
$("result").innerHTML =
  `Voor ${labels[k]} is het verschil nul. Omdat e⁰ gelijk is aan 1, krijgen we 1 ÷ ${precise(sum(e))} ≈ ${precise(p[k] * 100)}%. Het model kiest dus <b>${labels[k]}</b>.`;
