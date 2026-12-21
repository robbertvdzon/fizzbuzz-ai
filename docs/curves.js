"use strict";

// Eén punt per voltooide ronde. De eerste meting is de ongetrainde toestand.
function drawCurves(id, series, limit, unit = "") {
  const end = series[0].values.length - 1;
  const colors = ["#00665b", "#af411f", "#4759aa"];
  const x = i => 56 + 346 * i / Math.max(1, end);
  const y = v => 154 - 136 * v / limit;
  const grid = [0, limit / 2, limit].map(v =>
    `<path d="M56 ${y(v)}h346" stroke="#bdccc5" stroke-dasharray="4 3"/>
     <text x="50" y="${y(v)+5}" text-anchor="end">${fmt(v, Number.isInteger(v) ? 0 : 1)}${unit}</text>`
  ).join("");
  const curves = series.map(({values}, i) => {
    const points = values.map((v, j) => x(j) + "," + y(v)).join(" ");
    return `<polyline points="${points}" fill="none" stroke="${colors[i]}" stroke-width="2.4"/>
      <circle cx="${x(end)}" cy="${y(values[end])}" r="4" fill="${colors[i]}"/>`;
  }).join("");
  const legend = series.map(({name,values},i) =>
    `<span style="color:${colors[i]}">${name} · ${fmt(values[end], unit ? 1 : 4)}${unit}</span>`
  ).join("");
  $(id).innerHTML = `<b>Ronde ${end}</b><br>${legend}
    <svg viewBox="0 0 416 186" aria-hidden="true" font-size="15" fill="currentColor">
      ${grid}${curves}<text x="56" y="179">Start</text>
      ${end ? `<text x="402" y="179" text-anchor="end">Ronde ${end}</text>` : ""}
    </svg>`;
}
