import Foundation

let base = URL(fileURLWithPath: FileManager.default.currentDirectoryPath)
let stage = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
let fm = FileManager.default
try fm.createDirectory(at: stage, withIntermediateDirectories: true)
defer { try? fm.removeItem(at: stage) }
for (name, path) in ["pdr": "feature/learn/src/main/assets/pdr", "content": "core/data/src/main/assets/content",
                     "pdr.json": "feature/learn/src/main/assets/pdr/pdr.json",
                     "boat.json": "feature/car/src/main/assets/courses/boat.json"] {
    try fm.createSymbolicLink(at: stage.appendingPathComponent(name), withDestinationURL: base.appendingPathComponent(path))
}
let library = try Library(root: stage)
precondition(library.road.count == 34 && !library.water.isEmpty)
precondition(Set(library.questions.map(\.id)).count == library.questions.count)
for item in library.questions {
    precondition(item.answers.filter { $0.id == item.correctAnswerId }.count == 1)
    if let image = item.image { precondition(fm.fileExists(atPath: stage.appendingPathComponent(image).path)) }
}
for course in Course.allCases {
    if course != .boat { precondition(!library.exercises(for: library.road[0], course: course).isEmpty) }
    for _ in 0..<50 {
        let ticket = library.ticket(course)
        precondition(ticket.count == (course == .boat ? 10 : 20))
        precondition(ticket.allSatisfy { $0.categories.contains(course.rawValue) })
        precondition(Set(ticket.map { [$0.text, $0.image ?? ""] + $0.answers.map(\.text) }).count == ticket.count)
    }
    print(course.name, library.pool(course).count)
}
