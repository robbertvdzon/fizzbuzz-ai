"use strict";

// Vastgelegd met Qwen/Qwen3-0.6B, zonder chattemplate of extra tokens.
const examples = [
  {
    ids: [1912, 44256, 1147, 275, 1179, 409, 6073, 13],
    note: "‘zit’ bestaat uit twee tokens, ␣z en it. De punt krijgt ook een eigen ID. De spatie vóór ‘bank’ hoort bij token 6073.",
  },
  {
    ids: [1912, 44256, 1147, 275, 1179, 409, 11208, 3667, 17033, 13],
    note: "‘vensterbank’ wordt ␣ven, ster en bank. Voor ‘bank’ staat nu geen spatie. Daarom krijg je ID 17033 in plaats van 6073.",
  },
  {
    ids: [55262, 357, 371, 41919, 1179, 409, 6073, 13],
    note: "Ook hier heeft ␣bank nummer 6073. De tokenizer maakt geen onderscheid tussen een bank om op te zitten en een bank waar je geld stort.",
  },
];
const pieces = {
  13: ".", 275: "it", 357: "␣st", 371: "ort", 409: "␣de", 1147: "␣z",
  1179: "␣op", 1912: "De", 3667: "ster", 6073: "␣bank", 11208: "␣ven",
  17033: "bank", 41919: "␣geld", 44256: "␣kat", 55262: "Ik",
};
const choices = document.querySelectorAll("#choices button");
function showSentence(index) {
  const { ids, note } = examples[index];
  choices.forEach((button, i) => button.setAttribute("aria-pressed", String(i === index)));
  document.getElementById("pieces").innerHTML = ids.map(id =>
    `<span><b>${pieces[id]}</b>ID ${id}</span>`).join("");
  document.getElementById("dimensions").textContent =
    `${ids.length} tokens → ${ids.length} vectoren van elk 1.024 getallen`;
  document.getElementById("observation").textContent = note;
}
choices.forEach((button, i) => button.addEventListener("click", () => showSentence(i)));
showSentence(0);

// Een vaste aanvulling met de echte ID's van Qwen3-0.6B.
const continuation = [11208, 3667, 17033, 13, 151645];
const nextToken = document.getElementById("nextToken");
const restart = document.getElementById("restart");
let generated = 0;
function showStep() {
  const done = generated === continuation.length;
  const last = continuation[generated - 1];
  document.getElementById("roundLabel").textContent = generated
    ? `Stap ${generated} van ${continuation.length}` : "Begin · 6 invoertokens";
  const output = document.getElementById("continuation");
  output.textContent = "De kat zit op de";
  for (const id of continuation.slice(0, generated)) {
    if (id === 151645) break;
    const token = document.createElement("mark");
    token.textContent = pieces[id].replace("␣", " ");
    output.append(token);
  }
  document.getElementById("stepNote").textContent = done
    ? "ID 151645 is het einde van het bericht. De vier zichtbare tokens vormen samen ‘ vensterbank.’ Het stoptoken zelf blijft onzichtbaar."
    : generated === 0
      ? "Kies het eerste vervolg. Elke klik laat één voorspelstap zien."
      : `Gekozen token ‘${pieces[last]}’ (ID ${last}). ` +
        (last === 13 ? "De punt sluit de zin af. Is ook het bericht klaar?"
          : `De volgende voorspelling gebruikt nu ${6 + generated} tokens als context.`);
  nextToken.disabled = done;
  restart.disabled = !generated;
}
nextToken.onclick = () => { generated++; showStep(); };
restart.onclick = () => { generated = 0; showStep(); };
showStep();

const views = document.querySelectorAll("#vector-view button");
const cells = document.querySelectorAll(".vectors td");
const finalValues = Array.from(cells, cell => cell.textContent);
const note = document.getElementById("vector-note");
const finalNote = note.textContent;
views.forEach((button, index) => {
  button.onclick = () => {
    views.forEach(view => view.setAttribute("aria-pressed", String(view === button)));
    cells.forEach((cell, i) => {
      cell.textContent = index === 0 ? cell.dataset.start : finalValues[i];
    });
    note.textContent = index === 0
      ? "Volg de groene rij van plek 2 naar plek 7. Voor ‘kat’ zijn alle 1.024 waarden gelijk. In beide zinnen zoekt het model dezelfde rij op in de embeddingtabel."
      : finalNote;
  };
});
