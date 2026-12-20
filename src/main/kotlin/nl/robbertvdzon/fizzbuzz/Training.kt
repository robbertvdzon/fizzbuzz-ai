package nl.robbertvdzon.fizzbuzz

interface Training {
    fun fit(model: TrainableModel, examples: List<Example>, epochs: Int)
}
