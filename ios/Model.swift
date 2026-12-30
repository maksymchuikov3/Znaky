import Foundation

enum Course: String, CaseIterable, Identifiable {
    case car = "B", moto = "A", boat = "BOAT"
    var id: String { rawValue }
    var name: String {
        switch self {
        case .car: return "Авто"
        case .moto: return "Мото"
        case .boat: return "Човен"
        }
    }
    var detail: String {
        switch self {
        case .car: return "Категорія B"
        case .moto: return "Категорії A і A1"
        case .boat: return "Маломірні судна"
        }
    }
    var art: String {
        switch self {
        case .car: return "car"
        case .moto: return "moto"
        case .boat: return "boat"
        }
    }
}

struct Question: Decodable, Identifiable {
    struct Answer: Decodable, Identifiable {
        let id, text: String
    }
    let id, topicId, text, correctAnswerId: String
    let answers: [Answer]
    let categories: [String]
    let ruleRefs: [String]?
    let image: String?
}
struct Topic: Decodable, Identifiable {
    let id, number, title, block: String
}
struct Lesson: Identifiable {
    let id: Int
    let title: String
    let paragraphs: [String]
}
private struct RoadBook: Decodable {
    struct Section: Decodable {
        struct Point: Decodable {
            struct Block: Decodable {
                let mark, text: String?
                let rows: [[String]]?
            }
            let n: String
            let blocks: [Block]
        }
        let n: Int
        let title: String
        let points: [Point]
    }
    let sections: [Section]
}
private struct WaterBook: Decodable {
    struct Unit: Decodable {
        struct Card: Decodable {
            struct Quote: Decodable {
                let label: String
                let text: [String]
            }
            let title: String
            let quotes: [Quote]
        }
        let title: String
        let cards: [Card]
    }
    let lessons: [Unit]
}

struct Library {
    private struct Bank: Decodable {
        let topics: [Topic]
        let questions: [Question]
        let rules: [String: String]
    }
    let topics: [Topic]
    let rules: [String: String]
    let questions: [Question]
    struct Illustration: Decodable { let file, caption: String }
    let illustrations: [String: [Illustration]]
    let road, water: [Lesson]
    let root: URL

    init(root: URL) throws {
        self.root = root
        func read<T: Decodable>(_ path: String) throws -> T {
            try JSONDecoder().decode(T.self, from: Data(contentsOf: root.appendingPathComponent(path)))
        }
        illustrations = try read("pdr/ill/index.json")
        let bank: Bank = try read("content/questions.json")
        topics = bank.topics
        questions = bank.questions
        rules = bank.rules
        let book: RoadBook = try read("pdr.json")
        road = book.sections.map { section in
            let paragraphs = section.points.map { point in
                let lines = point.blocks.map { block -> String in
                    if let rows = block.rows {
                        return rows.map { $0.joined(separator: "  ·  ") }.joined(separator: "\n")
                    }
                    return [block.mark, block.text].compactMap { $0 }.joined(separator: " ")
                }
                return point.n + "  " + lines.joined(separator: "\n\n")
            }
            return Lesson(id: section.n, title: section.title, paragraphs: paragraphs)
        }
        let boats: WaterBook = try read("boat.json")
        water = boats.lessons.enumerated().map { index, unit in
            let paragraphs = unit.cards.map { card in
                let quotes = card.quotes.map { $0.label + "\n" + $0.text.joined(separator: "\n") }
                return ([card.title] + quotes).joined(separator: "\n\n")
            }
            return Lesson(id: index + 1, title: unit.title, paragraphs: paragraphs)
        }
    }

    func pool(_ course: Course) -> [Question] {
        questions.filter { $0.categories.contains(course.rawValue) }
    }

    func exercises(for lesson: Lesson, course: Course) -> [Question] {
        guard course != .boat else { return [] }
        let ids = Set(topics.filter {
            $0.id.hasPrefix("tr-") && $0.number.split(separator: ".").first.map(String.init) == String(lesson.id)
        }.map(\.id))
        return pool(course).filter { ids.contains($0.topicId) }
    }

    func ticket(_ course: Course) -> [Question] {
        let distribution = course == .boat ? [("TRAFFIC_RULES", 10)] :
            [("TRAFFIC_RULES", 10), ("ROAD_SAFETY", 4), ("VEHICLE", 4), ("FIRST_AID", 2)]
        let blocks = Dictionary(uniqueKeysWithValues: topics.map { ($0.id, $0.block) })
        var seen = Set<[String]>()
        var result = [Question]()
        let candidates = pool(course).filter { $0.id.hasPrefix("o-") }.shuffled()
        for (block, count) in distribution {
            var taken = 0
            for q in candidates where blocks[q.topicId] == block {
                let signature = [q.text, q.image ?? ""] + q.answers.map(\.text)
                guard seen.insert(signature).inserted else { continue }
                result.append(q)
                taken += 1
                if taken == count { break }
            }
            if taken != count { return [] }
        }
        return result
    }
}
