import FirebaseAI
import Shared

private struct GeneratedCardDto: Decodable {
    let word: String
    let description: String
    let translation: String
    // Optional: server prompt templates that predate transcription simply omit it.
    let transcription: String?
    // Optional: server prompt templates that predate example sentences simply omit it.
    let example: String?

    func toGeneratedCard() -> GeneratedCard {
        let transcription = self.transcription?.isEmpty == false ? self.transcription : nil
        let example = self.example?.isEmpty == false ? self.example : nil
        return GeneratedCard(
            word: word,
            description: description,
            translation: translation,
            transcription: transcription,
            example: example,
        )
    }
}

private struct GeneratedDecksResponseDto: Decodable {
    let decks: [GeneratedDeckDto]
}

private struct GeneratedDeckDto: Decodable {
    let deckName: String
    let cards: [GeneratedCardDto]
}

/// `DeckGenerator` (from `Shared`) backed directly by a Firebase AI Logic server prompt template on iOS.
/// Mirrors the androidMain `GeminiDeckGenerator`, which invokes the same callable prompt template.
final class GeminiDeckGeneratorImpl: DeckGenerator {

    // Initialize the Gemini Developer API backend service
    // Create a `TemplateGenerativeModel` instance
    private lazy var model = FirebaseAI.firebaseAI(backend: .googleAI()).templateGenerativeModel()

    func generateDeckByTitle(
        name: String,
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        wordCount: Int32,
        onResult: @escaping ([GeneratedCard]) -> Void,
        onError: @escaping (KotlinThrowable) -> Void
    ) {
        let inputs: [String: Any] = [
            "name": name,
            "learningEndonym": learningLanguage.endonym,
            "nativeEndonym": nativeLanguage.endonym,
            "levelCode": level.code,
            "levelDisplayName": level.displayName,
            "count": Int(wordCount),
        ]
        generate(templateID: "generate-language-deck-by-title", inputs: inputs, onResult: onResult, onError: onError)
    }

    func generateDeckByText(
        text: String,
        name: String,
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        onResult: @escaping ([GeneratedCard]) -> Void,
        onError: @escaping (KotlinThrowable) -> Void
    ) {
        let inputs: [String: Any] = [
            "text": text,
            "name": name,
            "learningEndonym": learningLanguage.endonym,
            "nativeEndonym": nativeLanguage.endonym,
            "levelCode": level.code,
            "levelDisplayName": level.displayName,
        ]
        generate(templateID: "generate-language-deck-by-text", inputs: inputs, onResult: onResult, onError: onError)
    }

    func generateDeckByTitles(
        names: [String],
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        onResult: @escaping ([String: [GeneratedCard]]) -> Void,
        onError: @escaping (KotlinThrowable) -> Void
    ) {
        let inputs: [String: Any] = [
            "names": names,
            "learningEndonym": learningLanguage.endonym,
            "nativeEndonym": nativeLanguage.endonym,
            "levelCode": level.code,
            "levelDisplayName": level.displayName,
        ]
        Task {
            do {
                let decks = try await generateDecks(templateID: "generate-language-deck-by-titles", inputs: inputs)
                onResult(decks)
            } catch {
                onError(KotlinThrowable(message: error.localizedDescription))
            }
        }
    }

    private func generate(
        templateID: String,
        inputs: [String: Any],
        onResult: @escaping ([GeneratedCard]) -> Void,
        onError: @escaping (KotlinThrowable) -> Void
    ) {
        Task {
            do {
                let cards = try await generateCards(templateID: templateID, inputs: inputs)
                onResult(cards)
            } catch {
                onError(KotlinThrowable(message: error.localizedDescription))
            }
        }
    }

    private func generateCards(templateID: String, inputs: [String: Any]) async throws -> [GeneratedCard] {
        let response = try await model.generateContent(
            templateID: templateID,
            inputs: inputs
        )

        guard let jsonResponse = response.text,
              let data = jsonResponse.data(using: .utf8) else {
            throw NSError(
                domain: "GeminiDeckGeneratorImpl",
                code: 1,
                userInfo: [NSLocalizedDescriptionKey: "Expected string response containing JSON array"]
            )
        }

        let dtos = try JSONDecoder().decode([GeneratedCardDto].self, from: data)
        return dtos.map { $0.toGeneratedCard() }
    }

    private func generateDecks(templateID: String, inputs: [String: Any]) async throws -> [String: [GeneratedCard]] {
        let response = try await model.generateContent(
            templateID: templateID,
            inputs: inputs
        )

        guard let jsonResponse = response.text,
              let data = jsonResponse.data(using: .utf8) else {
            throw NSError(
                domain: "GeminiDeckGeneratorImpl",
                code: 1,
                userInfo: [NSLocalizedDescriptionKey: "Expected string response containing JSON object"]
            )
        }

        let decks = try JSONDecoder().decode(GeneratedDecksResponseDto.self, from: data).decks
        return Dictionary(uniqueKeysWithValues: decks.map { deck in
            (deck.deckName, deck.cards.map { $0.toGeneratedCard() })
        })
    }
}
