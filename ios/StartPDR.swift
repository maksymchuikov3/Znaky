import SwiftUI
import UIKit

@main
struct StartPDR: App {
    @AppStorage("theme") private var theme = "system"
    var body: some Scene {
        WindowGroup {
            RootView().tint(Color(red: 0.08, green: 0.48, blue: 0.36))
                .preferredColorScheme(theme == "light" ? .light : theme == "dark" ? .dark : nil)
                .environment(\.locale, Locale(identifier: "uk_UA"))
        }
    }
}

struct RootView: View {
    @AppStorage("course") private var choice = ""
    @State private var library: Library?
    @State private var failed = false
    @State private var attempt = 0

    var body: some View {
        Group {
            if simulatorCheck {
                Guide(mode: "traffic", course: .car)
            } else if let library, let course = Course(rawValue: choice) {
                CourseRoot(library: library, course: course) { choice = "" }.id(course)
            } else if failed {
                VStack(spacing: 20) {
                    Text("Не вдалося відкрити навчальні матеріали")
                    Button("Спробувати ще раз") { failed = false; attempt += 1 }
                }
            } else if library == nil {
                ProgressView("Готуємо матеріали…")
            } else {
                CoursePicker { choice = $0.rawValue }
            }
        }
        .task(id: attempt) {
            do {
                guard let url = Bundle.main.resourceURL else { throw CocoaError(.fileNoSuchFile) }
                library = try await Task.detached { try Library(root: url) }.value
            } catch {
                print(error)
                failed = true
            }
        }
    }
}

struct SceneArt: View {
    let course: Course
    @Environment(\.colorScheme) private var scheme
    var body: some View {
        let asset = "scene_" + course.art + (scheme == .dark ? "" : "_day")
        if let file = Bundle.main.path(forResource: asset, ofType: "webp"),
           let image = UIImage(contentsOfFile: file) {
            Image(uiImage: image).resizable().scaledToFit()
                .frame(maxWidth: .infinity, maxHeight: 230)
                .accessibilityHidden(true)
        }
    }
}

struct CoursePicker: View {
    let choose: (Course) -> Void
    @State private var selected = Course.car
    var body: some View {
        ScrollView {
            VStack(spacing: 18) {
                Text("Старт ПДР").font(.largeTitle.bold())
                SceneArt(course: selected)
                Text("Оберіть тип транспорту").font(.title2.bold())
                ForEach(Course.allCases) { course in
                    Button { selected = course } label: {
                        HStack(spacing: 16) {
                            Image(systemName: course == .boat ? "ferry.fill" : course == .moto ? "scooter" : "car.fill")
                                .frame(width: 32)
                            VStack(alignment: .leading) {
                                Text(course.name).font(.headline)
                                Text(course.detail).font(.subheadline).foregroundStyle(.secondary)
                            }
                            Spacer()
                            Image(systemName: selected == course ? "checkmark.circle.fill" : "circle")
                        }.padding().background(.background, in: RoundedRectangle(cornerRadius: 20))
                    }.accessibilityAddTraits(selected == course ? .isSelected : [])
                }
                Button("Почати курс") { choose(selected) }.buttonStyle(Primary())
            }.padding(20)
        }.background(Color(uiColor: .systemGroupedBackground))
    }
}

struct Primary: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.font(.headline).foregroundStyle(.white)
            .frame(maxWidth: .infinity).padding()
            .background(Color(red: 0.05, green: 0.40, blue: 0.30), in: RoundedRectangle(cornerRadius: 18))
            .opacity(configuration.isPressed ? 0.72 : 1)
    }
}

struct CourseRoot: View {
    let library: Library
    let course: Course
    let change: () -> Void
    @StateObject private var study: Study
    init(library: Library, course: Course, change: @escaping () -> Void) {
        self.library = library
        self.course = course
        self.change = change
        _study = StateObject(wrappedValue: Study(course))
    }
    var body: some View {
        Dashboard(library: library, course: course, change: change).environmentObject(study)
    }
}

struct Dashboard: View {
    let library: Library
    let course: Course
    let change: () -> Void
    @EnvironmentObject private var study: Study
    private var index: Int { lessons.indices.contains(study.data.lesson) ? study.data.lesson : 0 }
    @State private var reading = false
    @AppStorage("theme") private var theme = "system"
    private var lessons: [Lesson] { course == .boat ? library.water : library.road }
    private var pool: [Question] { library.pool(course) }
    var body: some View {
        TabView {
            NavigationStack {
                ScrollView {
                    VStack(alignment: .leading, spacing: 18) {
                        SceneArt(course: course)
                        Text(course.detail).font(.subheadline).foregroundStyle(.secondary)
                        nextLesson
                        NavigationLink {
                            ReferenceList(course: course)
                        } label: { tile("Довідник", course == .boat ? "Правила плавання та знаки" : "Знаки, розмітка, допомога", "book") }
                        NavigationLink {
                            List(lessons) { lesson in
                                Button("\(lesson.id). " + lesson.title) {
                                    study.data.lesson = lesson.id - 1
                                    reading = true
                                }
                            }.navigationTitle("Зміст")
                        } label: {
                            Label(course == .boat ? "Усі уроки" : "Теорія ПДР", systemImage: "book.fill")
                                .font(.headline).padding(.vertical, 8)
                        }
                        if let pending = study.data.practice {
                            let bank = Dictionary(uniqueKeysWithValues: pool.map { ($0.id,$0) })
                            let questions = pending.ids.compactMap { bank[$0] }
                            if !questions.isEmpty && questions.count == pending.ids.count {
                                NavigationLink {
                                    Quiz(library: library, questions: questions, resume: pending)
                                } label: { tile("Продовжити практику", "Відповідей: \(pending.answers.count) з \(questions.count)", "play.fill") }
                            }
                        }
                        let due = pool.filter { (study.data.due[$0.id] ?? .distantFuture) <= Date() }
                        if !due.isEmpty {
                            NavigationLink {
                                Quiz(library: library, questions: due)
                            } label: { tile("Повторити сьогодні", String(due.count), "calendar") }
                        }
                        if !study.data.mistakes.isEmpty {
                            NavigationLink {
                                Quiz(library: library, questions: pool.filter { study.data.mistakes.contains($0.id) })
                            } label: { tile("Розібрати помилки", String(study.data.mistakes.count), "arrow.clockwise") }
                        }
                        if course != .boat {
                            NavigationLink("План до іспиту") { StudyPlan(library: library) }
                        }
                        HomeTiles(library: library, course: course)
                    }.padding()
                }
                .background(Color(uiColor: .systemGroupedBackground))
                .navigationTitle("Старт ПДР")
                .navigationDestination(isPresented: $reading) {
                    Reader(library: library, course: course, lessons: lessons, index: $study.data.lesson)
                }
            }.tabItem { Label("Головна", systemImage: "house") }
            NavigationStack {
                ExamStart(library: library, course: course)
            }.tabItem { Label(course == .boat ? "Тест" : "Іспит", systemImage: "timer") }
            NavigationStack {
                List {
                    Section {
                        NavigationLink("Прогрес і повторення") { StudyPanel(library: library) }
                        if course != .boat {
                            NavigationLink("План до іспиту") { StudyPlan(library: library) }
                        }
                        NavigationLink("Як користуватися") { CourseTour(course: course) }
                        Picker("Оформлення", selection: $theme) {
                            Text("Системне").tag("system")
                            Text("Світле").tag("light")
                            Text("Темне").tag("dark")
                        }
                    }
                    Section("Тип транспорту") {
                        Text(course.name + " · " + course.detail)
                        Button("Змінити транспорт", action: change)
                    }
                    Section("Про курс") {
                        Text("Незалежний навчальний проєкт. Матеріали доступні офлайн.")
                        NavigationLink("Джерела та документи") {
                            SourceList(library: library, course: course)
                        }
                    }
                }.navigationTitle("Профіль")
            }.tabItem { Label("Профіль", systemImage: "person") }
        }
    }

    @ViewBuilder private var nextLesson: some View {
        let lesson = lessons[index]
        let exercises = library.exercises(for: lesson, course: course)
        let remaining = exercises.filter { !study.data.learned.contains($0.id) }
        let unread = lessons.firstIndex { !study.data.read.contains($0.id) }
        let read = study.data.read.contains(lesson.id)
        let target = read && remaining.isEmpty ? (unread ?? index) : index
        if read && remaining.isEmpty && unread == nil && course != .boat {
            if pool.contains(where: { !study.data.learned.contains($0.id) }) {
                NavigationLink("Опрацювати інші теми") { Topics(library: library, questions: pool) }.buttonStyle(Primary())
            } else {
                NavigationLink("Пройти пробний іспит") { ExamStart(library: library, course: course) }.buttonStyle(Primary())
            }
        } else {
            Text("\(lessons[target].id). " + lessons[target].title).font(.title.bold())
            if read && !remaining.isEmpty {
                NavigationLink("Закріпити тему") {
                    Quiz(library: library, questions: Array(remaining.prefix(10)))
                }.buttonStyle(Primary())
            } else {
                let action = unread == nil ? "Повторити курс" : read ? "Наступна тема" : (index == 0 && study.data.read.isEmpty ? "Почати навчання" : "Продовжити навчання")
                Button(action) {
                    study.data.lesson = unread == nil ? 0 : target
                    reading = true
                }.buttonStyle(Primary())
            }
        }
    }

    private func tile(_ title: String, _ detail: String, _ icon: String) -> some View {
        HStack(spacing: 16) {
            Image(systemName: icon).font(.title2)
            VStack(alignment: .leading) {
                Text(title).font(.headline)
                Text(detail).font(.subheadline)
            }
            Spacer()
            Image(systemName: "chevron.right")
        }.foregroundStyle(Color(red: 0.22, green: 0.16, blue: 0.1))
            .padding().background(Color(red: 0.92, green: 0.86, blue: 0.79), in: RoundedRectangle(cornerRadius: 20))
    }
}

struct Reader: View {
    let library: Library
    let course: Course
    let lessons: [Lesson]
    @Binding var index: Int
    @EnvironmentObject private var study: Study
    @StateObject private var voice = Voice()
    @Environment(\.colorScheme) private var scheme
    private var lesson: Lesson { lessons[index] }
    var body: some View {
        let items = library.exercises(for: lesson, course: course)
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 22) {
                Text(lesson.title).font(.title.bold())
                HStack {
                    Button("Слухати") { voice.speak(lesson.paragraphs.joined(separator: " ")) }
                    Spacer()
                    Button("Зупинити") { voice.speak("") }
                }
                ForEach(lesson.paragraphs.indices, id: \.self) { i in
                    Text(lesson.paragraphs[i]).lineSpacing(5).textSelection(.enabled)
                    if course != .boat {
                        ForEach(library.illustrations[String(lesson.paragraphs[i].prefix { !$0.isWhitespace })] ?? [], id: \.file) { art in
                            let file = "pdr/ill/" + art.file + (scheme == .dark ? "_D.webp" : "_L.webp")
                            if let image = UIImage(contentsOfFile: library.root.appendingPathComponent(file).path) {
                                Image(uiImage: image).resizable().scaledToFit().accessibilityLabel(art.caption)
                                Text(art.caption).font(.caption).foregroundStyle(.secondary)
                            }
                        }
                    }
                }
                Button(study.data.read.contains(lesson.id) ? "Прочитано ✓" : "Позначити як прочитане") {
                    study.data.read.insert(lesson.id)
                }
                if !items.isEmpty {
                    NavigationLink("Закріпити тему · \(min(10, items.count))") {
                        Quiz(library: library, questions: Array(items.shuffled().prefix(10)))
                    }.buttonStyle(Primary())
                    if items.count > 10 {
                        NavigationLink("Усі питання розділу (\(items.count))") {
                            Quiz(library: library, questions: items)
                        }
                    }
                }
                if index + 1 < lessons.count {
                    Button("Наступна тема") { voice.speak(""); study.data.read.insert(lesson.id); index += 1 }.buttonStyle(Primary())
                } else {
                    NavigationLink("Усі теми для практики") {
                        Topics(library: library, questions: library.pool(course))
                    }
                }
            }.padding()
        }.id(lesson.id).onDisappear { voice.speak("") }
            .navigationTitle("Урок \(lesson.id) з \(lessons.count)")
            .navigationBarTitleDisplayMode(.inline)
    }
}

struct Topics: View {
    let library: Library
    let questions: [Question]
    var body: some View {
        let grouped = Dictionary(grouping: questions, by: \.topicId)
        List(library.topics) { topic in
            if let items = grouped[topic.id] {
                NavigationLink {
                    TopicPractice(library: library, title: topic.title, items: items)
                } label: {
                    VStack(alignment: .leading) {
                        Text(topic.number + ". " + topic.title)
                        Text("Питань: \(items.count)").font(.caption).foregroundStyle(.secondary)
                    }
                }
            }
        }.navigationTitle("Усі питання")
    }
}

struct HomeTiles: View {
    let library: Library
    let course: Course
    @EnvironmentObject private var study: Study
    @Environment(\.colorScheme) private var scheme
    @State private var editing = false
    @State private var order = [String]()
    private var all: [String] {
        course == .boat ? ["water","books","saved","dict","car","list"] : ["list","sit","dice","dict","saved","car"]
    }
    private var keys: [String] {
        guard let value = study.data.order, Set(value) == Set(all), value.count == all.count else { return all }
        return value
    }
    private var questions: [Question] { library.pool(course) }
    private let names = ["list":"Усі питання","sit":"Ситуації в 3D","dice":"20 випадкових","dict":"Словник","saved":"Збережене","car":"Огляд ТЗ","water":"Знаки на воді","books":"Правила плавання"]
    var body: some View {
        HStack {
            Text("Практика").font(.title2.bold())
            Spacer()
            Button("Змінити порядок") { order = keys; editing = true }
        }
        LazyVGrid(columns: [GridItem(.adaptive(minimum: 140), spacing: 12)], spacing: 12) {
            ForEach(keys, id: \.self) { key in
                NavigationLink { destination(key) } label: {
                    VStack(alignment: .leading) {
                        Text(names[key] ?? key).font(.headline).frame(maxWidth: .infinity, alignment: .leading)
                        let asset = (key == "water" ? "sit" : key == "books" ? "list" : key)
                        let file = "tile_ill_" + asset + (scheme == .dark ? "_dark" : "")
                        if let path = Bundle.main.path(forResource: file, ofType: "webp"), let image = UIImage(contentsOfFile: path) {
                            Image(uiImage: image).resizable().scaledToFit().frame(height: 72).accessibilityHidden(true)
                        }
                    }.padding(12).background(Color(uiColor: .secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 18))
                }.buttonStyle(.plain)
            }
        }.sheet(isPresented: $editing) {
            NavigationStack {
                List {
                    ForEach(order,id: \.self) { key in Text(names[key] ?? key) }
                        .onMove { order.move(fromOffsets: $0, toOffset: $1) }
                }.environment(\.editMode, .constant(.active))
                    .navigationTitle("Порядок карток")
                    .toolbar {
                        ToolbarItem(placement: .confirmationAction) {
                            Button("Готово") { study.data.order = order; editing = false }
                        }
                        ToolbarItem(placement: .cancellationAction) { Button("Скинути") { order = all } }
                    }
            }
        }
    }
    @ViewBuilder private func destination(_ key: String) -> some View {
        switch key {
        case "list": Topics(library: library, questions: questions)
        case "dice": Quiz(library: library, questions: Array(questions.shuffled().prefix(20)))
        case "saved":
            let saved = questions.filter { study.data.saved.contains($0.id) }
            if saved.isEmpty { ContentUnavailableView("Ще немає збережених питань", systemImage: "bookmark") }
            else { Quiz(library: library, questions: saved) }
        default:
            let mode = ["sit":"traffic","dict":"glossary","car":"overview"][key] ?? key
            Guide(mode: mode, course: course).navigationTitle(names[key] ?? key).navigationBarTitleDisplayMode(.inline)
        }
    }
}

struct CourseTour: View {
    let course: Course
    var body: some View {
        List {
            SceneArt(course: course)
            Section("1. Навчання") {
                Text(course == .boat ? "Відкрийте урок про судно та документи. У довіднику є правила плавання й знаки на воді." : "Почніть із першого розділу ПДР. Наприкінці позначте його прочитаним і закріпіть тему на практиці.")
            }
            Section("2. Розбір") {
                Text(course == .boat ? "Відкрийте огляд судна, обертайте модель і розберіть її на вузли." : "У ситуаціях 3D виберіть відповідь і порівняйте правильний проїзд із прикладом ДТП. Озвучення вмикається кнопкою.")
            }
            Section("3. Перевірка") {
                Text(course == .boat ? "Тренувальний тест містить 10 питань. За 20 хвилин дайте щонайменше 7 правильних відповідей." : "Пробний іспит містить 20 питань. За 20 хвилин можна припуститися двох помилок.")
                Text("У профілі відкрийте «Прогрес і повторення», щоб розібрати помилки, налаштувати нагадування або зберегти резервну копію.")
            }
        }.navigationTitle("Як користуватися")
    }
}

struct SourceList: View {
    let library: Library
    let course: Course
    var body: some View {
        let s = library.sources
        let documents = course == .boat ? s.boat : [s.bank,s.rules] + s.documents
        List(documents.indices, id: \.self) { i in
            let doc = documents[i]
            if let url = URL(string: doc.url), url.scheme == "https" {
                Link(destination: url) {
                    VStack(alignment: .leading) {
                        Text(doc.name + " " + (doc.number ?? ""))
                        Text(doc.date).font(.caption)
                        if let checked = doc.checked { Text("Дата звірки в базі · " + checked).font(.caption) }
                    }
                }
            }
        }.navigationTitle("Джерела")
    }
}

struct TopicPractice: View {
    let library: Library
    let title: String
    let items: [Question]
    @EnvironmentObject private var study: Study
    var body: some View {
        let left = items.filter { !study.data.learned.contains($0.id) }
        let wrong = items.filter { study.data.mistakes.contains($0.id) }
        List {
            Text(title).font(.title2.bold())
            NavigationLink("Усі питання · " + String(items.count)) { Quiz(library: library, questions: items) }
            if items.count > 10 {
                NavigationLink("10 випадкових") { Quiz(library: library, questions: Array(items.shuffled().prefix(10))) }
            }
            if !left.isEmpty {
                NavigationLink("Ще не опрацьовано · " + String(left.count)) { Quiz(library: library, questions: left) }
            }
            if !wrong.isEmpty {
                NavigationLink("Помилки · " + String(wrong.count)) { Quiz(library: library, questions: wrong) }
            }
        }.navigationTitle("Практика за темою")
    }
}
