"use strict";

const table = $("full");
const viewport = table.parentElement;
const indices = Array.from({ length: 64 }, (_, i) => i);
const decimal = (v, d = 4) =>
  v !== 0 && Math.abs(v) < 0.5 * 10 ** -d ? v.toExponential(2).replace(".", ",") : fmt(v, d);
const percent = (p) => decimal(100 * p) + "%";
const rowSelect = $("row");
rowSelect.replaceChildren(...indices.map((i) => new Option("h" + i, i)));

let m, f, n;

function overview() {
  const { x, a, p, k } = f;
  const powers = x.flatMap((bit, i) => (bit ? [2 ** (9 - i)] : []));
  $("bits").innerHTML = x
    .map((bit, i) => `<span class="${bit ? "on" : ""}">${2 ** (9 - i)}<b>${bit}</b></span>`)
    .join("");
  $("addition").textContent = `${n} = ${powers.join(" + ")} → ${x.join("")}`;
  $("summary").innerHTML =
    `<strong>${n} → ${display(n, k)} · ${labels[k]}</strong>` +
    p
      .map(
        (v, i) => `<div>${labels[i]}<i style="width:${v * 100}%"></i><span>${percent(v)}</span></div>`,
      )
      .join("");
  $("explain").textContent =
    `Alle 64 rijen rekenen. Van de tien bits staan er ${powers.length} op 1. De andere bits vermenigvuldigen hun gewicht met 0. Na ReLU geven ${a.filter((v) => v > 0).length} van de 64 neuronen een positieve waarde door.`;
}

function matrix() {
  const products = $("products").checked;
  const { x, z, a } = f;
  table.tHead.innerHTML = `<tr><th></th><th colspan="10">W₁ · ${products ? "bit × gewicht" : "gewichten per bit"}</th><th colspan="3">Verborgen laag</th><th colspan="4">W₂ᵀ · ${products ? "ReLU × gewicht" : "gewichten"}</th></tr>
      <tr><th>h</th>${x.map((bit, i) => `<th class="${bit ? "on" : "dim"}"><span>${2 ** (9 - i)}</span>× ${bit}</th>`).join("")}
      <th class="boundary">+ bias</th><th>Som</th><th>ReLU</th>${labels.map((name) => `<th>${name}</th>`).join("")}</tr>`;
  table.tBodies[0].innerHTML = indices
    .map((h) => {
      const left = m.w1[h]
        .map(
          (w, j) =>
            `<td class="${x[j] ? "on" : "dim"}" title="W₁[${h}, ${j}] · ${x[j]} × ${fmt(w, 6)}">${fmt(products ? w * x[j] : w, 3)}</td>`,
        )
        .join("");
      const right = m.w2
        .map(
          (row, i) =>
            `<td class="${a[h] ? "active" : "dim"}" title="W₂[${i}, ${h}] · ${fmt(a[h], 6)} × ${fmt(row[h], 6)}">${fmt(products ? row[h] * a[h] : row[h], 3)}</td>`,
        )
        .join("");
      return `<tr data-h="${h}"><th scope="row"><button aria-label="Volg neuron ${h}">${h}</button></th>${left}
          <td class="boundary">${fmt(m.b1[h], 3)}</td><td>${fmt(z[h], 3)}</td>
          <td class="${a[h] ? "active" : "dim"}">${fmt(a[h], 3)}</td>${right}</tr>`;
    })
    .join("");
  table.tFoot.innerHTML = `<tr><th colspan="14">Som van producten + uitvoerbias →</th>${f.s.map((s) => `<th>${fmt(s, 3)}</th>`).join("")}</tr>`;
}

function follow(h, scroll) {
  rowSelect.value = h;
  const rows = table.tBodies[0].rows;
  for (const row of rows) row.setAttribute("aria-selected", row.sectionRowIndex === h);
  if (scroll)
    viewport.scrollTop =
      rows[h].offsetTop - rows[0].offsetTop - viewport.clientHeight / 2 + table.tHead.offsetHeight;
  const parts = f.x.flatMap((bit, j) => (bit ? ["(" + fmt(m.w1[h][j]) + ")"] : []));
  const a = f.a[h];
  $("detail").innerHTML =
    `<b>h${h}</b> · ${parts.join(" + ")} + bias (${fmt(m.b1[h])}) ≈ ${fmt(f.z[h])} → ReLU = <b>${fmt(a)}</b>
    <div>${m.w2.map((row, k) => `<span>${labels[k]} · ${fmt(a)} × (${fmt(row[h])}) ≈ ${fmt(a * row[h])}</span>`).join("")}</div>`;
}

function strongest() {
  const contributions = f.a.map((v, h) => Math.abs(v * m.w2[f.k][h]));
  follow(winner(contributions), true);
}

function totals() {
  const { s, e, p, k } = f;
  $("sums").tBodies[0].innerHTML = labels
    .map(
      (label, i) => `<tr class="${i === k ? "winner" : ""}"><td>${label}</td>
    <td>${fmt(dot(f.a, m.w2[i]))}</td><td>${fmt(m.b2[i])}</td><td>${fmt(s[i])}</td>
    <td>${decimal(e[i], 6)}</td><td>${percent(p[i])}</td></tr>`,
    )
    .join("");
  $("formula").textContent =
    `Som exponenten ≈ ${e.map((v) => decimal(v, 6)).join(" + ")} ≈ ${fmt(sum(e), 6)}\nP(${labels[k]}) ≈ 1 / ${fmt(sum(e), 6)} ≈ ${percent(p[k])}`;
  $("verdict").textContent =
    `De hoogste kans hoort bij ${labels[k]}. Het model antwoordt “${display(n, k)}”. Volgens de spelregels is “${display(n, expected(n))}” juist. ${k === expected(n) ? "De voorspelling klopt." : "Hier maakt het model dus een fout."}`;
}

function refresh() {
  const valid = $("n").validity.valid;
  $("error").textContent = valid ? "" : "Vul een geheel getal van 1 tot en met 1023 in.";
  for (const id of ["work", "summary", "binary"]) $(id).hidden = !valid;
  if (!valid) return;
  n = $("n").valueAsNumber;
  m = weights[$("round").value];
  f = forward(m, n);
  overview();
  matrix();
  strongest();
  totals();
}
$("n").oninput = refresh;
$("round").onchange = refresh;
$("products").onchange = () => {
  matrix();
  follow(Number(rowSelect.value), false);
};
$("expand").onchange = () => {
  viewport.style.maxHeight = $("expand").checked ? "none" : "";
  follow(Number(rowSelect.value), true);
};
$("best").onclick = strongest;
rowSelect.onchange = () => follow(Number(rowSelect.value), true);
table.onclick = (event) => {
  const row = event.target.closest("[data-h]");
  if (row) follow(Number(row.dataset.h), false);
};
document.querySelectorAll("[data-num]").forEach(
  (b) =>
    (b.onclick = () => {
      $("n").value = b.dataset.num;
      refresh();
    }),
);
refresh();
