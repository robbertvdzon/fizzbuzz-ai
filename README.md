# Het bouwen van een eigen AI-model · FizzBuzz in Kotlin

[Lees het interactieve artikel op GitHub Pages](https://robbertvdzon.github.io/fizzbuzz-ai/) · [Volg 45 door beide matrices](https://robbertvdzon.github.io/fizzbuzz-ai/berekening.html#matrix)

Eén getal, tien bits, 64 verborgen neuronen en vier klassen. Dit Kotlin-project laat zien hoe een klein netwerk leert, waar het fouten maakt en hoe je het via Claude Code kunt gebruiken. De enige bibliotheek naast Kotlin in de applicatie is Jackson voor JSON.

## Interactieve hoofdstukken

- [Van bits naar een voorspelling](https://robbertvdzon.github.io/fizzbuzz-ai/berekening.html)
- [Hoe het netwerk leert](https://robbertvdzon.github.io/fizzbuzz-ai/training.html)
- [Zelf trainen in de browser](https://robbertvdzon.github.io/fizzbuzz-ai/trainen.html)
- [Claude Code koppelen](https://robbertvdzon.github.io/fizzbuzz-ai/claude.html)
- [Van tekst naar tokens](https://robbertvdzon.github.io/fizzbuzz-ai/tokens.html)

De browser gebruikt [model.js](docs/model.js) voor de voorspelling en [learn.js](docs/learn.js) voor de updates. Het [trainingsscherm](docs/lab.js) start met de Kotlin-gewichten uit ronde 0 en traint daarna lokaal in JavaScript. Kleine numerieke verschillen kunnen zich over veel updates opstapelen. De vaste voorbeelden in het artikel gebruiken de geëxporteerde Kotlin-gewichten.

## Zelf proberen

Gebruik JDK 21 en Maven 3.9. Voer de commando’s uit in de projectmap.

```sh
mvn clean package
java -jar target/fizzbuzz.jar experiment
java -jar target/fizzbuzz.jar predict 45 9 105
java -jar target/fizzbuzz.jar serve
```

Elke aanroep van de JAR traint het model opnieuw. Bij `serve` gebeurt dat één keer bij het starten, vóór het eerste verzoek. De demo gebruikt seed 42. De vier kansen staan in de volgorde `Number`, `Fizz`, `Buzz`, `FizzBuzz`. De klasse `Number` (Getal) geeft het oorspronkelijke getal terug.

Je ziet de voortgang elke 100 rondes. Wacht op `Server ready at`. Laat de server draaien en open een tweede terminal in dezelfde map met Claude Code geïnstalleerd.

```sh
./claude-demo.sh
```

Controleer bij de eventuele vertrouwensvraag de projectmap. Kies alleen voor een vertrouwde map `Yes, I trust this folder`. Typ eerst 45 en daarna 9. Met `/exit` keer je terug naar de shell. Of voer één voorspelling uit met `./claude-demo.sh --no-session-persistence -p 45`. De CLI kan een waarschuwing tonen over het onbekende model. Getest met Claude Code 2.1.332. Het script gebruikt alleen een dummywaarde voor `ANTHROPIC_AUTH_TOKEN` voor deze lokale sessie. Stop de server met Ctrl+C.

Zonder Claude Code werkt dezelfde server met curl.

```sh
curl http://127.0.0.1:18185/v1/messages \
  -H 'Content-Type: application/json' \
  -d '{"model":"fizzbuzz","max_tokens":16,"messages":[{"role":"user","content":"45"}]}'
```

De lokale demo ondersteunt tekst en streaming op de Messages-route. Alleen het laatste gebruikersbericht telt. Er is geen authenticatie, toolgebruik of echte tokenmeting. Laat de server op de loopback-interface staan.

## Code lezen

Begin bij [Main.kt](src/main/kotlin/nl/robbertvdzon/fizzbuzz/Main.kt). Hier komen de onderdelen samen. De tabel koppelt elke interface aan de implementatie in het bijbehorende `impl`-package. In [common](src/main/kotlin/nl/robbertvdzon/fizzbuzz/common) staan `Example` en `Label`. Het [model](src/main/kotlin/nl/robbertvdzon/fizzbuzz/model) definieert zelf `Prediction` en `Weights`.

| Interface | Implementatie | Verantwoordelijkheid |
| --- | --- | --- |
| [Encoder](src/main/kotlin/nl/robbertvdzon/fizzbuzz/encoder/Encoder.kt) | [BinaryEncoder](src/main/kotlin/nl/robbertvdzon/fizzbuzz/encoder/impl/BinaryEncoder.kt) | Een getal omzetten in tien bits |
| [Model](src/main/kotlin/nl/robbertvdzon/fizzbuzz/model/Model.kt) | [ModelService](src/main/kotlin/nl/robbertvdzon/fizzbuzz/model/impl/ModelService.kt) | Voorspellen en via `TrainableModel` de gewichten bijstellen |
| [Training](src/main/kotlin/nl/robbertvdzon/fizzbuzz/training/Training.kt) | [TrainingService](src/main/kotlin/nl/robbertvdzon/fizzbuzz/training/impl/TrainingService.kt) | Voorbeelden schudden en het model trainen |
| [Report](src/main/kotlin/nl/robbertvdzon/fizzbuzz/report/Report.kt) | [ReportService](src/main/kotlin/nl/robbertvdzon/fizzbuzz/report/impl/ReportService.kt) | Voorspellingen vergelijken met de labels |
| [Messages](src/main/kotlin/nl/robbertvdzon/fizzbuzz/api/Messages.kt) | [FizzBuzzMessages](src/main/kotlin/nl/robbertvdzon/fizzbuzz/api/impl/FizzBuzzMessages.kt) | Tekst omzetten en de gekozen klasse teruggeven |

[MessagesApi.kt](src/main/kotlin/nl/robbertvdzon/fizzbuzz/api/impl/MessagesApi.kt) verzorgt HTTP, JSON en server-sent events. [SiteExport.kt](src/main/kotlin/nl/robbertvdzon/fizzbuzz/tools/SiteExport.kt) schrijft met `exportSnapshots` de gewichten voor de interactieve webpagina’s naar `docs/weights.js`.

### Welke onderdelen gebruiken elkaar?

Elke pijl wijst naar een package waarvan de code een type of functie gebruikt. De onderliggende `impl`-packages horen bij hun eigen onderdeel. Alles wordt als één Maven-project gebouwd.

```mermaid
flowchart TD
    api --> encoder
    api --> model
    api --> common
    training --> encoder
    training --> model
    training --> common
    report --> model
    report --> common
    tools -->|Weights| model
    model --> common
    classDef core fill:#d5f4e7,stroke:#00675e,color:#103b38
    classDef shared fill:#e2eef9,stroke:#185680,color:#12304c
    class model,encoder core
    class common shared
```

`Main.kt` gebruikt alle zeven packages en koppelt de concrete implementaties aan elkaar. Zo krijgt de API een encoder en een getraind model. Bij `export` verzamelt `Main.kt` de gewichten voor ronde 0, 1, 10, 100 en 500. De exportfunctie in `tools` hoeft alleen die momentopnamen te kunnen schrijven.

### Hoe wordt het model getraind?

Bij 105 maken de spelregels het label FizzBuzz. Alleen de bits gaan de voorspelling in. Het model gebruikt het label om de fout te berekenen en zijn gewichten bij te stellen.

```mermaid
sequenceDiagram
    participant App as Main.kt
    participant Data as FizzBuzzExamples
    participant Bits as BinaryEncoder
    participant Trainer as TrainingService
    participant Net as ModelService
    App->>Data: examples(101..1023)
    Data->>Bits: encode(105)
    Bits-->>Data: 0001101001
    Data-->>App: 923 voorbeelden met bits en label
    App->>Trainer: fit(model, trainingSet, 500)
    loop 500 rondes
        Trainer->>Trainer: Schud de voorbeelden en bepaal de leersnelheid
        loop Elk van de 923 voorbeelden
            Trainer->>Net: learn(bits, doel, leersnelheid)
            Net->>Net: Voorspel, bereken de fout en werk de gewichten bij
        end
    end
    Trainer-->>App: Hetzelfde model is nu getraind
```

### Hoe komt het antwoord terug in Claude Code?

Bij het starten van de server traint `Main.kt` het model één keer. Daarna volgt elk verzoek deze route.

```mermaid
sequenceDiagram
    participant Client as Claude Code
    participant HTTP as MessagesApi
    participant Text as FizzBuzzMessages
    participant Bits as BinaryEncoder
    participant Net as ModelService
    Client->>HTTP: POST /v1/messages
    HTTP->>Text: answer("45")
    Text->>Bits: encode(45)
    Bits-->>Text: 0000101101
    Text->>Net: predict(bits)
    Net-->>Text: Prediction met FizzBuzz en vier kansen
    Text->>Text: Log invoer, antwoord en modelkans
    Text-->>HTTP: FizzBuzz
    HTTP-->>Client: JSON of streaming
```

### Volg 45 door de broncode

1. [Main.kt](src/main/kotlin/nl/robbertvdzon/fizzbuzz/Main.kt) koppelt de onderdelen aan elkaar. Bij `predict 45` en `serve` gebruikt het programma seed 42. Het traint eerst en houdt de getallen 1 tot en met 100 buiten de training.
2. [BinaryEncoder.kt](src/main/kotlin/nl/robbertvdzon/fizzbuzz/encoder/impl/BinaryEncoder.kt) zet 45 om in `0000101101`. Alleen de posities voor 32, 8, 4 en 1 leveren een bijdrage.
3. [ModelService.kt](src/main/kotlin/nl/robbertvdzon/fizzbuzz/model/impl/ModelService.kt) voert de voorspelling uit. In `activate` combineert elk van de 64 neuronen zijn rij van W₁ met de invoer. Het telt zijn bias erbij op en vervangt een negatieve uitkomst door nul. In `softmax` combineert het model de 64 activaties met de vier rijen van W₂ en de vier uitvoerbiases. Voor 45 zijn de scores afgerond 4,174, −3,471, −19,082 en 17,758.
4. De interface [Model.kt](src/main/kotlin/nl/robbertvdzon/fizzbuzz/model/Model.kt) beschrijft wat `predict` teruggeeft. In `ModelService.predict` kiest het netwerk de klasse met de hoogste kans. Dat is FizzBuzz. De [kleine illustratie](docs/fizzbuzz-45.svg) in het artikel gebruikt ter verduidelijking zes bits en drie neuronen. Het getrainde netwerk heeft tien bits en 64 neuronen.
5. Bij `serve` verwerkt [MessagesApi.kt](src/main/kotlin/nl/robbertvdzon/fizzbuzz/api/impl/MessagesApi.kt) het HTTP-verzoek. [FizzBuzzMessages.kt](src/main/kotlin/nl/robbertvdzon/fizzbuzz/api/impl/FizzBuzzMessages.kt) controleert de tekst, roept dezelfde encoder en voorspelfunctie aan en geeft het antwoord terug. Bij de klasse `Number` stuurt de adapter het oorspronkelijke getal terug.

### Waar veranderen de gewichten?

[FizzBuzzExamples.kt](src/main/kotlin/nl/robbertvdzon/fizzbuzz/training/impl/FizzBuzzExamples.kt) maakt de voorbeelden voor training en test. Zo levert `examples(45..45)` één voorbeeld op met getal 45, invoerbits `0000101101` en doel `FizzBuzz`. De spelregels bepalen het doel. Bij het voorspellen ziet het model alleen de bits.

`Main.kt` geeft de voorbeelden voor 101 t/m 1023 aan de trainer. De voorbeelden voor 1 t/m 100 gaan alleen naar de evaluatie.

[TrainingService.kt](src/main/kotlin/nl/robbertvdzon/fizzbuzz/training/impl/TrainingService.kt) schudt de voorbeelden en roept voor elk voorbeeld één keer `learn` aan. Een ronde bevat 923 updates.

Wat doet `trainer.fit(model, trainingSet, 500)`? De trainer doorloopt de 923 voorbeelden 500 keer, telkens in een andere volgorde. Bij 105 krijgt `model.learn` de bits `0001101001`, het doel `FizzBuzz` en de leersnelheid. Het model berekent vier kansen en past de gewichten en biases aan. Het volgende voorbeeld gebruikt die bijgewerkte waarden. Na 461.500 updates kun je op hetzelfde model `predict` aanroepen. Daarom geeft `fit` geen nieuw model terug.

In `ModelService.learn` is de fout per uitgang de voorspelde kans min de doelwaarde. Die doelwaarde is 1 voor de juiste klasse en 0 voor de andere drie. De methode gebruikt de oude W₂ om de fout terug te rekenen naar de verborgen laag. Daarna past hij ook W₂ aan. De biases krijgen hun eigen update. Zo verandert het gedrag bij de volgende voorspelling.

## Tests en testdekking

Voer `mvn clean verify` uit en open daarna `target/site/jacoco/index.html` in je browser. JaCoCo meet welke regels en vertakkingen van de Kotlin-code de tests doorlopen. De JavaScript-demo’s op de website vallen buiten deze meting.

De tests vergelijken de resultaten van alle drie de seeds met `docs/resultaten.txt`. Ze schrijven de vijf momentopnamen naar een tijdelijke map en vergelijken die met `docs/weights.js`. De HTTP-tests gebruiken een vrije lokale poort.

## Reproduceren

De trainingsset bevat 101 t/m 1023. Op 1 t/m 100 scoren de seeds 42, 43 en 44 respectievelijk 94, 94 en 92 goed. Alle drie scoren 923/923 op de trainingsset. [Bekijk de fouten](docs/resultaten.txt).

De site draait vanuit [docs](docs) zonder bundler. Na wijzigingen aan het model kun je de vijf momentopnamen en het meetrapport opnieuw maken.

```sh
java -jar target/fizzbuzz.jar export
java -jar target/fizzbuzz.jar experiment > docs/resultaten.txt
```

Controleer daarna ook de toelichting, regressietests en de [screenshot](docs/claude-code.png) tegen de nieuwe uitkomsten.
