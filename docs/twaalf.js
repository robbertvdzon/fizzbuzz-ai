"use strict";
for (let n = 1; n <= 100; n++) {
  const b = document.createElement("button"),
    k = forward(weights[500], n).k;
  b.onclick = () => (location.href = "berekening.html?n=" + n);
  b.textContent = n;
  b.title = `${n} → ${display(n, k)} · verwacht ${display(n, expected(n))}`;
  b.setAttribute("aria-label", b.title);
  if (k !== expected(n)) b.className = "miss";
  $("testgrid").append(b);
}
const f = forward(weights[500], 12);
$("case12").innerHTML = labels
  .map(
    (v, i) =>
      `<div class="distribution"><b>${v}</b><div class="track"><i style="width:${100 * f.p[i]}%"></i></div><span>${f.p[i] < 0.0001 ? "<0,01" : fmt(100 * f.p[i], 2)}%</span></div>`,
  )
  .join("");
$("rounds12").innerHTML =
  "<table><tr><th>Ronde</th><th>Antwoord</th><th>Kans op Fizz</th></tr>" +
  Object.entries(weights)
    .map(([e, m]) => {
      const r = forward(m, 12);
      return `<tr><td>${e}</td><td>${display(12, r.k)}</td><td>${fmt(100 * r.p[1], 2)}%</td></tr>`;
    })
    .join("") +
  "</table>";
