import SwiftUI
import UIKit

struct ExamStart: View {
    let library: Library
    let course: Course
    @EnvironmentObject private var study:Study
    @State private var ticket = [Question]()
    @State private var showing=false
    @State private var error=false
    private var boat:Bool { course == .boat }
    var body:some View {
        ScrollView {
            VStack(alignment:.leading,spacing:14) {
                PageTitle(title:boat ? "Тест":"Іспит",course:course)
                if study.data.interrupted == true && !showing {
                    Label("Попередню спробу перервано",systemImage:"exclamationmark.circle").padding().panel()
                }
                VStack(spacing:16){
                    HStack(spacing:14) {
                        Image(systemName:"timer").font(.largeTitle).foregroundStyle(Color(ink:0x2F7359)).frame(width:64,height:64).background(Color(ink:0x2F7359).opacity(0.1),in:Circle())
                        VStack(alignment:.leading,spacing:6){
                            Text(boat ? "Тест за правилами":"Пробний іспит").font(.title3.bold())
                            Text(boat ? "10 питань, 20 хвилин":"20 питань, 20 хвилин")
                            Text(boat ? "Потрібно 7 правильних":"Допускаються 2 помилки")
                        }.font(.footnote)
                        Spacer(minLength:0)
                    }
                    Divider()
                    Button {
                        ticket=library.ticket(course)
                        error=ticket.isEmpty
                        if !error {study.data.interrupted=true;showing=true}
                    } label: { Label(boat ? "Почати тест":"Почати іспит",systemImage:"play.fill") }.buttonStyle(Primary())
                    if error { Text("Замало питань для повного білета.") }
                }.padding(16).panel(24)
                if boat {
                    VStack(alignment:.leading,spacing:6) {
                        Text("Це не повний іспит").bold()
                        Text("Тест охоплює правила плавання. Лоції, погоди й першої допомоги тут немає.").font(.subheadline)
                        NavigationLink("Усі питання"){Topics(library:library,questions:library.pool(course))}
                    }.padding().panel()
                } else {
                    NavigationLink {StudyPlan(library:library)} label:{
                        HStack {
                            Label("План підготовки",systemImage:"calendar")
                            Spacer()
                            Text(study.data.examDate?.formatted(date:.numeric,time:.omitted) ?? "Обрати дату").font(.footnote)
                        }.padding().panel()
                    }
                }
                Text(boat ? "ПОПЕРЕДНІ ТЕСТИ":"ПОПЕРЕДНІ ІСПИТИ").font(.footnote.bold()).foregroundStyle(.secondary)
                if study.data.attempts.isEmpty {
                    Text(boat ? "Результати з’являться після першого тесту":"Результати з’являться після першого іспиту")
                        .font(.subheadline).foregroundStyle(.secondary).frame(maxWidth:.infinity).padding().panel()
                }
                ForEach(study.data.attempts) { a in
                    NavigationLink {
                        AttemptReview(library:library,attempt:a)
                    } label: {
                        HStack {
                            Image(systemName:a.passed ? "checkmark.circle.fill":"xmark.circle.fill").foregroundStyle(a.passed ? Color.green:Color.red)
                            VStack(alignment:.leading){
                                Text(a.interrupted == true ? "Перервано":a.passed ? "Складено":"Не складено").font(.headline)
                                Text(a.date.formatted(date:.numeric,time:.shortened)).font(.footnote)
                            }
                            Spacer()
                            Text("\(a.correct)/\(a.count)").bold()
                            Image(systemName:"chevron.right").font(.caption)
                        }.padding().panel()
                    }.buttonStyle(.plain)
                }
            }.padding(16)
        }.background(Backdrop()).navigationBarTitleDisplayMode(.inline)
            .fullScreenCover(isPresented:$showing) {
                NavigationStack { Quiz(library: library, questions: ticket, exam: course) }
            }
    }
}

struct AttemptReview: View {
    let library: Library
    let attempt: Attempt
    var body: some View {
        let lookup=Dictionary(uniqueKeysWithValues:library.questions.map{($0.id,$0)})
        let questions=(attempt.ids ?? []).compactMap{lookup[$0]}
        let wrong=questions.filter{attempt.answers?[$0.id] != $0.correctAnswerId}
        List {
            Text("\(attempt.correct) із \(attempt.count)").font(.title.bold())
            if !wrong.isEmpty { NavigationLink("Опрацювати помилки"){ Quiz(library:library,questions:wrong) } }
            ForEach(questions){ q in
                DisclosureGroup(q.text){
                    if let file=q.image,let image=UIImage(contentsOfFile:library.root.appendingPathComponent(file).path){Image(uiImage:image).resizable().scaledToFit()}
                    Text("Ваша відповідь · "+(q.answers.first{$0.id == attempt.answers?[q.id]}?.text ?? "Пропущено"))
                    Text("Правильна відповідь · "+(q.answers.first{$0.id == q.correctAnswerId}?.text ?? "")).bold()
                    ForEach(q.ruleRefs ?? [],id:\.self){ref in if let rule=library.rules[ref]{Text(ref+" · "+rule)}}
                }
            }
        }.navigationTitle("Розбір")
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
        .background(Backdrop())
        .toolbar(.hidden,for:.tabBar)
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
            Button("Вийти", role: .destructive) {
                study.data.attempts.insert(Attempt(id:UUID(),date:Date(),correct:correct,count:items.count,passed:false,ids:items.map(\.id),answers:answers,interrupted:true),at:0)
                study.data.interrupted=false
                dismiss()
            }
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
            study.data.interrupted=false
            let passed = answers.count == items.count && correct >= (exam == .boat ? 7 : 18)
            study.data.attempts.insert(Attempt(id: UUID(), date: Date(), correct: correct, count: items.count, passed: passed,ids:items.map(\.id),answers:answers), at: 0)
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

    private func outline(_ q:Question, _ id:String) -> Color {
        if let chosen=answers[q.id], exam == nil {
            if id == q.correctAnswerId {return Color(ink:0x2F865E)}
            if id == chosen {return .red}
        }
        return selected == id ? .blue : .clear
    }

    private func segment(_ i:Int) -> Color {
        let question=items[i]
        if let answer=answers[question.id] {
            if exam != nil {return Color(ink:0x2F7359)}
            return answer == question.correctAnswerId ? Color(ink:0x2F865E) : .red
        }
        return i == current ? .blue : Color.secondary.opacity(0.25)
    }
    @ViewBuilder private var progress:some View {
        if items.count > 30 {
            ProgressView(value:Double(current+1),total:Double(items.count))
        } else {
            HStack(spacing:4) {
                ForEach(items.indices,id:\.self) { i in
                    Capsule().fill(segment(i)).frame(height:5)
                }
            }.accessibilityElement(children:.ignore).accessibilityLabel("Відповідей \(answers.count) із \(items.count)")
        }
    }

    private func page(_ q: Question) -> some View {
        VStack(alignment: .leading, spacing: 16) {
            progress
            Button {
                if study.data.saved.contains(q.id) { study.data.saved.remove(q.id) }
                else { study.data.saved.insert(q.id) }
            } label: {
                Label(study.data.saved.contains(q.id) ? "У збереженому" : "Зберегти питання", systemImage: study.data.saved.contains(q.id) ? "bookmark.fill" : "bookmark")
            }
            Text(q.text).font(.title3.bold())
            if let file = q.image { picture(file) }
            if exam == nil && answers[q.id] == nil { Toggle("Є сумнів у відповіді", isOn: $unsure) }
            ForEach(q.answers) { a in
                Button {
                    selected = a.id
                    if exam == nil { answers[q.id] = a.id; study.record(q, a.id, unsure: unsure) }
                } label: {
                    HStack {
                        Image(systemName: (selected ?? answers[q.id]) == a.id ? "checkmark.circle.fill" : "circle")
                        Text(a.text).frame(maxWidth: .infinity, alignment: .leading)
                    }.padding().panel(16)
                    .overlay {
                        RoundedRectangle(cornerRadius:16).stroke(outline(q,a.id),lineWidth:2)
                    }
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
                let similar = Related.questions(for:missed,in:library.pool(study.course),seen:Set(items.map(\.id)))
                if !similar.isEmpty {
                    NavigationLink("Схожі питання за правилами") {
                        Quiz(library: library, questions: similar)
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
