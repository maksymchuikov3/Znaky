import SwiftUI
import UserNotifications
import UniformTypeIdentifiers

struct Attempt: Codable, Identifiable {
    let id: UUID
    let date: Date
    let correct, count: Int
    let passed: Bool
    var ids: [String]?
    var answers: [String:String]?
    var interrupted: Bool?
}

struct PracticeState: Codable {
    let ids: [String]
    let answers: [String:String]
    let current: Int
}

struct StudyData: Codable {
    var positions:[Int:Int]?
    var interactions:String?
    var rightCount: Int?
    var answerCount: Int?
    var closedPlan: Bool?
    var interrupted: Bool?
    var order: [String]?
    var practice: PracticeState?
    var lesson = 0
    var read = Set<Int>()
    var saved = Set<String>()
    var mistakes = Set<String>()
    var learned = Set<String>()
    var due = [String: Date]()
    var streak = [String: Int]()
    var attempts = [Attempt]()
    var examDate: Date?
    var reminder: Date?
    var lastStudied: Date?
    var dailyAnswers = Set<String>()
}

@MainActor final class Study: ObservableObject {
    let course: Course
    private var key: String { "study.v1." + course.id }
    @Published var data: StudyData {
        didSet {
            if let encoded = try? JSONEncoder().encode(data) { UserDefaults.standard.set(encoded, forKey: key) }
        }
    }
    init(_ course: Course) {
        self.course = course
        let raw = UserDefaults.standard.data(forKey: "study.v1." + course.id)
        var saved = raw.flatMap { try? JSONDecoder().decode(StudyData.self, from: $0) } ?? StudyData()
        saved.learned.subtract(saved.mistakes)
        data = saved
    }

    private var undoKey: String { key + ".beforeImport" }
    var canUndo: Bool {
        guard let date = UserDefaults.standard.object(forKey: undoKey + ".date") as? Date else { return false }
        return Date().timeIntervalSince(date) < 7 * 86400
    }
    func restore(_ restored: StudyData) {
        guard let before = try? JSONEncoder().encode(data) else { return }
        UserDefaults.standard.set(before, forKey: undoKey)
        UserDefaults.standard.set(Date(), forKey: undoKey + ".date")
        var normalized = restored
        normalized.learned.subtract(restored.mistakes)
        data = normalized
    }
    func undo() {
        guard canUndo, let raw = UserDefaults.standard.data(forKey: undoKey),
              var previous = try? JSONDecoder().decode(StudyData.self, from: raw) else { return }
        previous.reminder = data.reminder
        UserDefaults.standard.removeObject(forKey: undoKey)
        UserDefaults.standard.removeObject(forKey: undoKey + ".date")
        data = previous
    }

    func record(_ question: Question, _ answer: String, unsure: Bool = false) {
        let id = question.id
        var change = data
        if let last = change.lastStudied, !Calendar.current.isDateInToday(last) { change.dailyAnswers.removeAll() }
        change.lastStudied = Date()
        change.dailyAnswers.insert(id)
        change.answerCount = min(change.answerCount ?? 0, 100000000) + 1
        if question.correctAnswerId == answer { change.rightCount = min(change.rightCount ?? 0, 100000000) + 1 }
        if question.correctAnswerId == answer {
            change.mistakes.remove(id)
            change.learned.insert(id)
        } else {
            change.learned.remove(id)
            change.mistakes.insert(id)
        }
        let next = Review.next(id: id, level: change.streak[id], due: change.due[id],
                               right: question.correctAnswerId == answer, unsure: unsure, exam: change.examDate, now: Date())
        change.streak[id] = next.0
        change.due[id] = next.1
        data = change
    }

    func readiness(_ total: Int) -> String {
        let recent = data.attempts.filter { $0.interrupted != true }.prefix(5)
        guard !recent.isEmpty, total > 0 else { return "Після першого іспиту" }
        let average = recent.map { Double($0.correct) / Double($0.count) }.reduce(0,+) / Double(recent.count)
        let points = Int((average * 60).rounded() + (Double(data.learned.count) / Double(total) * 40).rounded())
        return (recent.count < 3 ? "≈" : "") + String(points) + "%"
    }
}

struct StudyBackup: FileDocument, Codable {
    static var readableContentTypes: [UTType] { [.json] }
    let course: String
    let data: StudyData
    init(course: String, data: StudyData) { self.course = course; self.data = data }
    init(configuration: ReadConfiguration) throws {
        self = try JSONDecoder().decode(Self.self, from: configuration.file.regularFileContents ?? Data())
    }
    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        FileWrapper(regularFileWithContents: try JSONEncoder().encode(self))
    }
}

struct StudyPanel: View {
    let library: Library
    var backupOnly:Bool = false
    @EnvironmentObject private var study: Study
    @State private var exporting = false
    @State private var importing = false
    @State private var undo = false
    @State private var candidate: StudyData?
    @State private var info = ""
    private var pool: [Question] { library.pool(study.course) }

    var body: some View {
        let lessons = study.course == .boat ? library.water : library.road
        let d = study.data
        Form {
            if !backupOnly {
            Section("Мій курс · " + study.course.name) {
                LabeledContent("Прочитано уроків", value: "\(d.read.count) з \(lessons.count)")
                LabeledContent("Правильні відповіді", value: "\(d.learned.count) з \(pool.count)")
                if study.course != .boat {
                    LabeledContent("Індекс підготовки", value: study.readiness(pool.count))
                    Text("60% — результат останніх п’яти іспитів, 40% — охоплення питань. До трьох спроб оцінка попередня.").font(.footnote)
                    NavigationLink("План до іспиту") { StudyPlan(library: library) }
                }
            }
            Section("Практика") {
                practice("Помилки", d.mistakes)
                practice("Збережене", d.saved)
                practice("Повторити сьогодні", Set(d.due.filter { $0.value <= Date() }.keys))
            }
            Section("Останні спроби") {
                if d.attempts.isEmpty { Text("Спроб ще немає") }
                ForEach(d.attempts.prefix(10)) { a in
                    LabeledContent(a.date.formatted(date: .numeric, time: .shortened), value: "\(a.correct)/\(a.count) · " + (a.interrupted == true ? "Перервано" : a.passed ? "Складено" : "Не складено"))
                }
            }
            Reminder()
            }
            Section("Резервна копія курсу для iOS") {
                Button("Експортувати у Файли") { exporting = true }
                Button("Відновити з файлу") { importing = true }
                if study.canUndo {
                    Button("Скасувати відновлення") { undo = true }
                }
                if !info.isEmpty { Text(info) }
            }
        }.navigationTitle(backupOnly ? "Резервна копія" : "Прогрес")
        .confirmationDialog("Повернути стан до імпорту? Зміни після імпорту буде втрачено.", isPresented: $undo, titleVisibility: .visible) {
            Button("Повернути попередній стан", role: .destructive) { study.undo(); info = "Попередній стан повернуто" }
            Button("Скасувати", role: .cancel) {}
        }
        .fileExporter(isPresented: $exporting, document: StudyBackup(course: study.course.id, data: d), contentType: .json, defaultFilename: "StartPDR-" + study.course.id) { result in
            if case .failure = result { info = "Не вдалося записати файл" }
        }
        .fileImporter(isPresented: $importing, allowedContentTypes: [.json]) { result in
            do {
                let url = try result.get()
                let allowed = url.startAccessingSecurityScopedResource()
                defer { if allowed { url.stopAccessingSecurityScopedResource() } }
                let restored = try JSONDecoder().decode(StudyBackup.self, from: Data(contentsOf: url))
                let ids = Set(pool.map(\.id))
                let r = restored.data
                guard restored.course == study.course.id, lessons.indices.contains(r.lesson),
                      r.learned.union(r.mistakes).union(r.saved).isSubset(of: ids),
                      r.attempts.allSatisfy({ $0.count == (study.course == .boat ? 10 : 20) && (0...$0.count).contains($0.correct) })
                else { throw CocoaError(.fileReadCorruptFile) }
                candidate = r
            } catch { info = "Не вдалося прочитати копію цього курсу. Дані не змінено." }
        }
        .confirmationDialog("Замінити дані поточного курсу?", isPresented: Binding(get: { candidate != nil }, set: { if !$0 { candidate = nil } }), titleVisibility: .visible) {
            Button("Відновити", role: .destructive) {
                if var restored = candidate {
                    restored.reminder = study.data.reminder
                    study.restore(restored)
                    info = "Курс відновлено"
                }
            }
            Button("Скасувати", role: .cancel) {}
        }
    }

    @ViewBuilder private func practice(_ name: String, _ ids: Set<String>) -> some View {
        let items = pool.filter { ids.contains($0.id) }
        if items.isEmpty { LabeledContent(name, value: "0") }
        else { NavigationLink(name + " · " + String(items.count)) { Quiz(library: library, questions: items) } }
    }
}

struct StudyPlan: View {
    let library: Library
    @EnvironmentObject private var study: Study
    var body: some View {
        let d = study.data
        let left = library.pool(study.course).filter { !d.learned.contains($0.id) }
        Form {
            DatePicker("Дата іспиту", selection: Binding(get: { d.examDate ?? Date() }, set: { study.data.examDate = $0;study.data.closedPlan=false }), in: Calendar.current.startOfDay(for: Date())..., displayedComponents: .date)
            if let date = d.examDate {
                let calendar = Calendar.current
                let days = max(1,calendar.dateComponents([.day], from: calendar.startOfDay(for: Date()), to: calendar.startOfDay(for: date)).day ?? 1)
                let count = Int(ceil(Double(left.count) / Double(max(1,days - 3))))
                Text("Залишилося питань: \(left.count). Орієнтир на день: \(count).")
                if days <= 3 {
                    NavigationLink("Пройти пробний іспит") { ExamStart(library: library, course: study.course) }
                }
                if count > 0 {
                    NavigationLink("Заняття на сьогодні") {
                        Quiz(library: library, questions: Array(left.prefix(min(count, 20))))
                    }
                }
                Button("Прибрати дату") { study.data.examDate = nil }
            } else { Button("Обрати сьогодні") { study.data.examDate = Date() } }
        }.navigationTitle("План до іспиту")
    }
}

struct Reminder: View {
    @EnvironmentObject private var study: Study
    @State private var time = Date()
    @State private var error = false
    var body: some View {
        Section("Нагадування") {
            DatePicker("Щодня", selection: $time, displayedComponents: .hourAndMinute)
            Button(study.data.reminder == nil ? "Нагадувати" : "Змінити час") {
                Task {
                    let center = UNUserNotificationCenter.current()
                    do {
                        guard try await center.requestAuthorization(options: [.alert,.sound]) else { error = true; return }
                        let content = UNMutableNotificationContent()
                        content.title = "Старт ПДР"
                        content.body = study.course.name + " · Час продовжити навчання"
                        content.sound = .default
                        let trigger = UNCalendarNotificationTrigger(dateMatching: Calendar.current.dateComponents([.hour,.minute], from: time), repeats: true)
                        try await center.add(UNNotificationRequest(identifier: study.course.id, content: content, trigger: trigger))
                        study.data.reminder = time
                        error = false
                    } catch { self.error = true }
                }
            }
            if error { Text("Перевірте дозвіл на сповіщення в налаштуваннях iOS.") }
            if study.data.reminder != nil {
                Button("Вимкнути", role: .destructive) {
                    UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: [study.course.id])
                    study.data.reminder = nil
                }
            }
        }.onAppear { time = study.data.reminder ?? Date() }
    }
}
