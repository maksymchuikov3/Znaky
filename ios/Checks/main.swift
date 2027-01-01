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

let today = Calendar.current.startOfDay(for: Date())
func plus(_ days: Int) -> Date { Calendar.current.date(byAdding: .day, value: days, to: today)! }
func schedule(_ old: Int?, _ due: Int, _ right: Bool = true, _ unsure: Bool = false, _ exam: Date? = nil) -> (Int, Date) {
    Review.next(id: "test", level: old, due: plus(due), right: right, unsure: unsure, exam: exam, now: today)
}
precondition(schedule(nil,0) == (1,plus(1)))
precondition(schedule(2,2) == (2,plus(2)))
precondition(schedule(2,0,true,true) == (2,plus(1)))
precondition(schedule(4,0) == (5,plus(60)))
precondition(schedule(3,0,false) == (0,today))
precondition(schedule(0,0,false) == (0,plus(1)))
precondition((plus(3)..<plus(9)).contains(schedule(4,0,true,false,plus(9)).1))

func fixture(_ id:String, _ text:String, _ rules:[String]) -> Question {
    Question(id:id,topicId:"demo",text:text,correctAnswerId:"a",answers:[.init(id:"a",text:"yes")],categories:["B"],ruleRefs:rules,image:nil)
}
let baseQuestion = fixture("0","test",["a","b"])
let candidates = [baseQuestion,fixture("1","test",["a","b"]),fixture("2","partial",["a"]),fixture("3","extra",["a","b","c"]),fixture("4","exact",["a","b"])]
precondition(Related.questions(for:[baseQuestion],in:candidates,seen:[]).first?.id == "4")
precondition(Related.questions(for:[baseQuestion],in:candidates,seen:["4"]).first?.id == "3")
precondition(Related.questions(for:[baseQuestion],in:candidates,seen:["2","3","4"]).isEmpty)
