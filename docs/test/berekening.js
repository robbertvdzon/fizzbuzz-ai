"use strict";

const model = weights[500];
const { x, z, a, s, e, p, k } = forward(model, 45);
const neuron = 6;
const fizzbuzz = labels.indexOf("FizzBuzz");
const powers = x.map((_, i) => 2 ** (9 - i));
const number = (v) => fmt(v, 4);
const precise = (v) => v < 0.000001 ? v.toExponential(3).replace(".", ",") : fmt(v, 7);
const cell = (v, style = "") => `<td class="${style}">${number(v)}</td>`;
const headings = labels.map((label) => `<th>${label}</th>`).join("");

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

// Toon de kolommen van W₂ als rijen naast de bijbehorende neuronen van W₁.
const rows = model.w1.map((row, h) => {
  const inputs = row.map((w, j) => cell(w, x[j] ? "bit" : "")).join("");
  const outputs = model.w2.map((weights, i) =>
    cell(weights[h], i === fizzbuzz ? "output key" : "output")).join("");
  const products = model.w2.map((weights, i) =>
    cell(a[h] * weights[h], i === fizzbuzz ? "key" : "")).join("");
  return `<tr class="${h === neuron ? "focus" : ""}"><th scope="row">${h}</th>
    ${inputs}${cell(model.b1[h])}${cell(z[h])}${cell(a[h], "key")}${outputs}${products}</tr>`;
});
const sums = model.w2.map((row) => dot(row, a));
const totalRow = (name, values) =>
  `<tr><th scope="row">${name}</th><td colspan="17"></td>${values.map(v => cell(v)).join("")}</tr>`;
$("full").innerHTML = `<thead>
  <tr><th></th><th colspan="10" class="bit">W₁ · gewicht per bitpositie</th>
  <th colspan="3">Verborgen laag</th><th colspan="4" class="output">W₂ · gewicht per uitkomst</th>
  <th colspan="4">Bijdragen</th></tr>
  <tr><th>Neuron</th>${powers.map((v,i) => `<th class="${x[i] ? "bit" : ""}">${v}</th>`).join("")}
  <th>Bias</th><th>Som</th><th>ReLU</th>${headings}${headings}</tr></thead>
  <tbody>${rows.join("")}</tbody>
  <tfoot>${totalRow("Totaal", sums)}${totalRow("Bias", model.b2)}${totalRow("Score", s)}</tfoot>`;
$("totals").textContent =
  `Van de 64 neuronen geven er ${a.filter(v => v > 0).length} een positieve waarde door. Voor FizzBuzz tellen hun bijdragen op tot ${number(sums[fizzbuzz])}. Met de bias van ${number(model.b2[fizzbuzz])} komt de score op ${number(s[fizzbuzz])}.`;

$("scores").innerHTML = `<thead><tr><th>Uitkomst</th><th>Score</th><th>Verschil</th>
  <th>e<sup>verschil</sup></th><th>Kans</th></tr></thead><tbody>${labels.map((label, i) =>
    `<tr class="${i === k ? "winner" : ""}"><th scope="row">${label}</th>
    ${cell(s[i])}${cell(s[i] - s[k])}<td>${precise(e[i])}</td><td>${precise(p[i] * 100)}%</td></tr>`
  ).join("")}</tbody>`;
$("result").innerHTML =
  `Voor ${labels[k]} is het verschil nul. Omdat e⁰ gelijk is aan 1, krijgen we 1 ÷ ${precise(sum(e))} ≈ ${precise(p[k] * 100)}%. Het model kiest dus <b>${labels[k]}</b>.`;
