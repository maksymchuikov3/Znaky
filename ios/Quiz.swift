import SwiftUI
import UIKit

struct ExamStart: View {
    let library: Library
    let course: Course
    @State private var ticket = [Question]()
    @State private var showing = false
    @State private var error = false
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                SceneArt(course: course)
                Text(course.detail).font(.headline)
                if course == .boat {
                    Text("10 питань · 20 хвилин · від 7 правильних відповідей")
                    Text("Цей тест охоплює лише частину програми. Лоція, погода й перша допомога до нього не входять.")
                } else {
                    Text("20 питань · 20 хвилин · до 2 помилок")
                    Text("Третя помилка завершує іспит. Пропущені питання можна пройти пізніше в межах цієї спроби.")
                }
                Button(course == .boat ? "Почати тест" : "Почати іспит") {
                    ticket = library.ticket(course)
                    error = ticket.isEmpty
                    showing = !error
                }.buttonStyle(Primary())
                if error { Text("Замало питань для повного білета.") }
            }.padding()
        }.navigationTitle(course == .boat ? "Тест за правилами" : "Пробний іспит")
            .fullScreenCover(isPresented: $showing) {
                NavigationStack { Quiz(library: library, questions: ticket, exam: course) }
            }
    }
}

struct Quiz: View {
    let library: Library
    let exam: Course?
    @Environment(\.dismiss) private var dismiss
    @EnvironmentObject private var study: Study
    @State private var current = 0
    @State private var answers = [String: String]()
    @State private var unsure = false
    @State private var selected: String?
    @State private var done = false
    @State private var exit = false
    @State private var zoom: String?
    @State private var remaining = 1200
    @State private var deadline: ContinuousClock.Instant?
    @Environment(\.scenePhase) private var phase

    init(library: Library, questions: [Question], exam: Course? = nil, resume: PracticeState? = nil) {
        self.library = library
        self.exam = exam
        if let resume, resume.ids == questions.map(\.id), questions.indices.contains(resume.current),
           Set(resume.ids).count == questions.count, Set(resume.answers.keys).isSubset(of: Set(resume.ids)) {
            _current = State(initialValue: resume.current)
            _answers = State(initialValue: resume.answers)
        }
        _items = State(initialValue: questions)
    }
    // Freeze the random order for this presentation across SwiftUI updates.
    @State private var items: [Question]
    private var missed: [Question] {
        items.filter { answers[$0.id] != $0.correctAnswerId }
    }
    private var correct: Int { items.count - missed.count }

    var body: some View {
        ScrollView {
            if done { summary }
            else if items.indices.contains(current) { page(items[current]) }
            else { Text("Для цієї теми немає питань.") }
        }
        .id(done ? -1 : current)
        .navigationTitle(done ? "Результат" : "Питання \(current + 1) з \(items.count)")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            if exam != nil && !done {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Вийти") { exit = true }
                }
                ToolbarItem(placement: .primaryAction) {
                    Text(String(format: "%02d:%02d", remaining / 60, remaining % 60)).monospacedDigit()
                }
            }
        }
        .alert("Завершити спробу?", isPresented: $exit) {
            Button("Продовжити", role: .cancel) {}
            Button("Вийти", role: .destructive) { dismiss() }
        }
        .sheet(item: Binding<Photo?>(get: { zoom.map { Photo(id: $0) } }, set: { zoom = $0?.id })) { photo in
            NavigationStack {
                ScrollView([.horizontal, .vertical]) { picture(photo.id, large: true) }
                    .toolbar { Button("Закрити") { zoom = nil } }
            }
        }
        .task {
            guard exam != nil else { return }
            if deadline == nil { deadline = ContinuousClock.now.advanced(by: .seconds(1200)) }
            while !done && !Task.isCancelled {
                refresh()
                do { try await Task.sleep(for: .milliseconds(250)) } catch { return }
            }
        }
        .onChange(of: answers) { _, _ in checkpoint() }
        .onChange(of: current) { _, _ in checkpoint() }
        .onChange(of: done) { _, finished in
            guard finished else { return }
            guard let exam else { study.data.practice = nil; return }
            let passed = answers.count == items.count && correct >= (exam == .boat ? 7 : 18)
            study.data.attempts.insert(Attempt(id: UUID(), date: Date(), correct: correct, count: items.count, passed: passed), at: 0)
        }
        .onChange(of: phase) { _, state in if state == .active { refresh() } }
    }

    private struct Photo: Identifiable { let id: String }

    @ViewBuilder private func picture(_ file: String, large: Bool = false) -> some View {
        if let image = UIImage(contentsOfFile: library.root.appendingPathComponent(file).path) {
            if large { Image(uiImage: image).resizable().scaledToFit().frame(width: max(700, image.size.width)) }
            else {
                Button { zoom = file } label: {
                    Image(uiImage: image).resizable().scaledToFit().clipShape(RoundedRectangle(cornerRadius: 12))
                }.accessibilityLabel("Збільшити ілюстрацію")
            }
        } else { Text("Не вдалося відкрити ілюстрацію").foregroundStyle(.red) }
    }

    private func page(_ q: Question) -> some View {
        VStack(alignment: .leading, spacing: 16) {
            ProgressView(value: Double(answers.count), total: Double(items.count))
            Button {
                if study.data.saved.contains(q.id) { study.data.saved.remove(q.id) }
                else { study.data.saved.insert(q.id) }
            } label: {
                Label(study.data.saved.contains(q.id) ? "У збереженому" : "Зберегти питання", systemImage: study.data.saved.contains(q.id) ? "bookmark.fill" : "bookmark")
            }
            Text(q.text).font(.title3.bold())
            if let file = q.image { picture(file) }
            if exam == nil && answers[q.id] == nil { Toggle("Не впевнений у відповіді", isOn: $unsure) }
            ForEach(q.answers) { a in
                Button {
                    selected = a.id
                    if exam == nil { answers[q.id] = a.id; study.record(q, a.id, unsure: unsure) }
                } label: {
                    HStack {
                        Image(systemName: (selected ?? answers[q.id]) == a.id ? "checkmark.circle.fill" : "circle")
                        Text(a.text).frame(maxWidth: .infinity, alignment: .leading)
                    }.padding().background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 16))
                }.foregroundStyle(.primary).disabled(answers[q.id] != nil)
            }
            if exam != nil {
                Button("Відповісти") {
                    refresh()
                    guard !done, let selected, items[current].id == q.id else { return }
                    answers[q.id] = selected
                    study.record(q, selected)
                    if exam != .boat && answers.count - correct > 2 { done = true }
                    else { advance() }
                }.buttonStyle(Primary()).disabled(selected == nil).opacity(selected == nil ? 0.45 : 1)
                if answers.count + 1 < items.count {
                    Button("Пропустити") { advance() }
                } else { Text("Останнє питання без відповіді").font(.footnote) }
            } else if let answer = answers[q.id] {
                Text(answer == q.correctAnswerId ? "Правильно" : "Помилка").font(.headline)
                explanation(q)
                Button(answers.count == items.count ? "Завершити" : "Далі") { advance() }.buttonStyle(Primary())
            }
        }.padding()
    }

    private func explanation(_ q: Question) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            if let right = q.answers.first(where: { $0.id == q.correctAnswerId }) {
                Text("Правильна відповідь: " + right.text).bold()
            }
            ForEach(q.ruleRefs ?? [], id: \.self) { ref in
                if let text = library.rules[ref] { Text(ref + " · " + text).font(.callout) }
            }
        }
    }

    private var summary: some View {
        LazyVStack(alignment: .leading, spacing: 18) {
            Text("\(correct) з \(items.count)").font(.largeTitle.bold())
            if let exam {
                let pass = answers.count == items.count && correct >= (exam == .boat ? 7 : 18)
                Text(pass ? "Складено" : "Не складено").font(.title.bold())
                if remaining == 0 { Text("Час вичерпано") }
                if exam == .boat { Text("Перевірено лише правила плавання.") }
            }
            if !missed.isEmpty {
                let refs = Set(missed.flatMap { $0.ruleRefs ?? [] })
                let used = Set(items.map(\.id))
                let similar = library.pool(study.course).filter { !used.contains($0.id) && !refs.isDisjoint(with: $0.ruleRefs ?? []) }
                if !similar.isEmpty {
                    NavigationLink("Схожі питання за правилами") {
                        Quiz(library: library, questions: Array(similar.shuffled().prefix(10)))
                    }
                }
                NavigationLink("Опрацювати помилки") { Quiz(library: library, questions: missed) }
            }
            Button("Готово") { dismiss() }.buttonStyle(Primary())
            if !missed.isEmpty { Text("Помилки та пропущені питання").font(.title2.bold()) }
            ForEach(missed) { q in
                Divider()
                Text(q.text).font(.headline)
                if let file = q.image { picture(file) }
                if let chosen = q.answers.first(where: { $0.id == answers[q.id] }) {
                    Text("Ваша відповідь: " + chosen.text)
                } else { Text("Без відповіді") }
                explanation(q)
            }
        }.padding()
    }

    private func checkpoint() {
        guard exam == nil, !done else { return }
        study.data.practice = PracticeState(ids: items.map(\.id), answers: answers, current: current)
    }

    private func advance() {
        unsure = false
        selected = nil
        for step in 1...items.count {
            let next = (current + step) % items.count
            if answers[items[next].id] == nil { current = next; return }
        }
        done = true
    }

    private func refresh() {
        guard let deadline, !done else { return }
        let diff = ContinuousClock.now.duration(to: deadline).components
        remaining = max(0, Int(diff.seconds) + (diff.attoseconds > 0 ? 1 : 0))
        if remaining == 0 { zoom = nil; exit = false; done = true }
    }
}
