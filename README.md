# Kan een neuraal netwerk FizzBuzz leren?

[Lees het interactieve artikel op GitHub Pages](https://robbertvdzon.github.io/fizzbuzz-ai/) · [Volg 23 door beide matrices](https://robbertvdzon.github.io/fizzbuzz-ai/matrices.html)

Eén getal, tien bits, 64 verborgen neuronen en vier klassen. Dit Kotlin-project laat zien hoe een klein netwerk leert, waar het fouten maakt en hoe je het via Claude Code kunt gebruiken. De enige bibliotheek naast Kotlin in de applicatie is Jackson voor JSON.

## Interactieve hoofdstukken

- [Van bits naar een voorspelling](https://robbertvdzon.github.io/fizzbuzz-ai/berekening.html)
- [Hoe het netwerk leert](https://robbertvdzon.github.io/fizzbuzz-ai/training.html)
- [Zelf trainen in de browser](https://robbertvdzon.github.io/fizzbuzz-ai/trainen.html)
- [De fout bij 12](https://robbertvdzon.github.io/fizzbuzz-ai/twaalf.html)
- [Claude Code koppelen](https://robbertvdzon.github.io/fizzbuzz-ai/claude.html)
- [Van tekst naar tokens](https://robbertvdzon.github.io/fizzbuzz-ai/tokens.html)

De browser gebruikt [model.js](docs/model.js) voor de voorspelling en [learn.js](docs/learn.js) voor de updates. Het [trainingsscherm](docs/lab.js) start met de Kotlin-gewichten uit ronde 0 en traint daarna lokaal in JavaScript. Kleine numerieke verschillen kunnen zich over veel updates opstapelen. De vaste voorbeelden in het artikel gebruiken de geëxporteerde Kotlin-gewichten.

## Zelf proberen

Gebruik JDK 21 en Maven 3.9. Voer de commando’s uit in de projectmap.

```sh
mvn clean package
java -jar target/fizzbuzz.jar experiment
java -jar target/fizzbuzz.jar predict 15 12 105
java -jar target/fizzbuzz.jar serve
```

Elk commando traint het model opnieuw. De demo gebruikt seed 42. De vier kansen staan in de volgorde Getal, Fizz, Buzz, FizzBuzz. Getal geeft het oorspronkelijke getal terug.

Laat de server draaien en open een tweede terminal in dezelfde map met Claude Code geïnstalleerd.

```sh
./claude-demo.sh
```

Typ eerst 15 en daarna 12. Of voer één voorspelling uit met `./claude-demo.sh --no-session-persistence -p 15`. De CLI kan een waarschuwing tonen over het onbekende model. Getest met Claude Code 2.1.332. Het script gebruikt een dummy-sleutel voor deze lokale sessie. Stop de server met Ctrl+C.

Zonder Claude Code werkt dezelfde server met curl.

```sh
curl http://127.0.0.1:18185/v1/messages \
  -H 'Content-Type: application/json' \
  -d '{"model":"fizzbuzz","max_tokens":16,"messages":[{"role":"user","content":"15"}]}'
```

De lokale demo ondersteunt tekst en streaming op de Messages-route. Alleen het laatste gebruikersbericht telt. Er is geen authenticatie, toolgebruik of echte tokenmeting. Laat de server op de loopback-interface staan.

## Code lezen

Begin bij [Main.kt](src/main/kotlin/nl/robbertvdzon/fizzbuzz/Main.kt). In [dezelfde map](src/main/kotlin/nl/robbertvdzon/fizzbuzz) vind je de interfaces. De implementaties staan in [impl](src/main/kotlin/nl/robbertvdzon/fizzbuzz/impl).

| Onderdeel | Verantwoordelijkheid |
| --- | --- |
| Encoder | Positief getal omzetten in tien bits |
| TrainingData | Voorbeelden met de juiste labels maken |
| Model en TrainableModel | Voorspellen en via backpropagation gewichten aanpassen |
| Training | Voorbeelden schudden en 500 rondes trainen |
| Report | Voorspellingen vergelijken met de labels |
| Messages | Tekst omzetten en de gekozen klasse teruggeven |
| [MessagesApi](src/main/kotlin/nl/robbertvdzon/fizzbuzz/api/MessagesApi.kt) | HTTP, JSON en server-sent events |

## Reproduceren

De trainingsset bevat 101 t/m 1023. Op 1 t/m 100 scoren de seeds 42, 43 en 44 respectievelijk 94, 94 en 92 goed. Alle drie scoren 923/923 op de trainingsset. [Bekijk de fouten](docs/resultaten.txt).

De site draait vanuit [docs](docs) zonder bundler. Na wijzigingen aan het model kun je de vijf momentopnamen en het meetrapport opnieuw maken.

```sh
java -jar target/fizzbuzz.jar export
java -jar target/fizzbuzz.jar experiment > docs/resultaten.txt
```

Controleer daarna ook de toelichting, regressietests en de [screenshot](docs/claude-code.png) tegen de nieuwe uitkomsten.
