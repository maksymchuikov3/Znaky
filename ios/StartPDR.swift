import SwiftUI
import UIKit

@main
struct StartPDR: App {
    @AppStorage("theme") private var theme = "system"
    var body: some Scene {
        WindowGroup {
            RootView().tint(Color(ink:0x2F7359))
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
            } else if let library {
                CoursePicker(library:library) { choice = $0.rawValue }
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
    @State private var lifted=false
    @Environment(\.colorScheme) private var scheme
    var body: some View {
        let asset = "scene_" + course.art + (scheme == .dark ? "" : "_day")
        if let file = Bundle.main.path(forResource: asset, ofType: "webp"),
           let image = UIImage(contentsOfFile: file) {
            Color.clear.aspectRatio(4,contentMode:.fit)
                .overlay {
                    GeometryReader { geo in
                        let w=geo.size.width
                        Image(uiImage:image).resizable().frame(width:w,height:w * 520 / 1200)
                            .offset(y: -w * (course == .boat ? 165 : 134)/1200)
                    }
                }.clipShape(RoundedRectangle(cornerRadius:18))
                .scaleEffect(lifted ? 0.97 : 1)
                .onTapGesture {
                    withAnimation(.spring()){lifted=true}
                    DispatchQueue.main.asyncAfter(deadline:.now()+0.18){withAnimation(.spring()){lifted=false}}
                }
                .accessibilityHidden(true)
        }
    }
}

extension Color {
    init(ink: Int) {
        self.init(red: Double((ink >> 16) & 255)/255, green: Double((ink >> 8) & 255)/255, blue: Double(ink & 255)/255)
    }
}
extension Course {
    var fullName: String { self == .car ? "Автомобіль" : self == .moto ? "Мотоцикл" : "Човен" }
    var symbol: String { self == .car ? "car.side.fill" : self == .boat ? "ferry.fill" : "scooter" }
}
struct Backdrop: View {
    @Environment(\.colorScheme) private var scheme
    var body: some View {
        let values = scheme == .dark ? [0x2A2D33,0x25282E,0x202328] : [0xF1F3F6,0xEAEEF2,0xE6EAEF]
        LinearGradient(colors: values.map { Color(ink:$0) }, startPoint:.top, endPoint:.bottom).ignoresSafeArea()
    }
}
struct Panel: ViewModifier {
    @Environment(\.colorScheme) private var scheme
    let radius: CGFloat
    func body(content: Content) -> some View {
        let fill = scheme == .dark ? Color(ink:0x34373E).opacity(0.85) : Color.white.opacity(0.94)
        content.background(fill, in: RoundedRectangle(cornerRadius:radius))
    }
}
extension View {
    func panel(_ radius: CGFloat = 20) -> some View { modifier(Panel(radius: radius)) }
}
struct Policies: View {
    @Environment(\.dismiss) private var dismiss
    var body: some View {
        ScrollView {
            VStack(alignment:.leading,spacing:14) {
                Text("Політика конфіденційності").font(.title2.bold())
                Text("«Старт ПДР» працює без облікового запису й реклами. Прогрес, відповіді, дата іспиту та налаштування зберігаються на пристрої.")
                Text("Файл прогресу створюється за вашим запитом. Ви обираєте місце зберігання. Сам файл не зашифровано. Після видалення застосунку експортовані копії можуть залишитися.")
                Text("Нагадування можна вимкнути в застосунку або параметрах iOS.")
                Text("Умови користування").font(.title2.bold())
                Text("Це незалежний навчальний проєкт для підготовки до теоретичного іспиту. За наявності розбіжностей керуйтеся офіційними джерелами, переліченими в налаштуваннях.")
                Button("Зрозуміло") { dismiss() }.buttonStyle(Primary())
            }.padding(24)
        }
    }
}

struct CoursePicker: View {
    let library: Library
    let choose: (Course) -> Void
    @State private var selected = Course.car
    @State private var restore = false
    @State private var policy = false
    @Environment(\.colorScheme) private var scheme
    @Environment(\.dynamicTypeSize) private var size
    var body: some View {
        GeometryReader { geo in
            let height = min(geo.size.height * 0.72, size.isAccessibilitySize ? 550 : 370)
            let scene = geo.size.height - height + 30
            VStack(spacing:-30) {
                ZStack(alignment:.top) {
                    Guide(mode:"cockpit",course:selected).allowsHitTesting(false).accessibilityHidden(true)
                    (Text("Старт ").foregroundColor(scheme == .dark ? .white : Color(ink:0x24344F)) +
                     Text("ПДР").foregroundColor(Color(ink:scheme == .dark ? 0x7FE8D2 : 0x054A3E)))
                        .font(.system(size:40,weight:.heavy)).lineLimit(1).minimumScaleFactor(0.6)
                        .padding(.top,scene / geo.size.width >= 430.0/390 ? geo.size.width * 0.25 : 38)
                }.frame(height:scene).clipped().background(Color(ink:scheme == .dark ? 0x1B1F2E : 0xE3E7EE).ignoresSafeArea(edges:.top))
                ScrollView {
                    VStack(spacing:12) {
                        Text("Тип транспорту").font(.title2.bold())
                        let layout = size.isAccessibilitySize ? AnyLayout(VStackLayout(spacing:8)) : AnyLayout(HStackLayout(spacing:9))
                        layout {
                            ForEach(Course.allCases) { item in
                                Button { selected = item } label: {
                                    VStack(spacing:6) {
                                        Image(systemName:item.symbol).font(.system(size:26))
                                            .foregroundStyle(item == selected ? Color(ink:0x2F7359) : .secondary)
                                        Text(item == .car ? item.name : item.fullName).font(.footnote.bold()).lineLimit(1).minimumScaleFactor(0.65)
                                    }.frame(maxWidth:.infinity,minHeight:78)
                                        .background(Color(ink:0x2F7359).opacity(item == selected ? 0.12 : 0.025), in:RoundedRectangle(cornerRadius:17))
                                        .overlay(RoundedRectangle(cornerRadius:17).stroke(item == selected ? Color(ink:0x2F7359) : Color.secondary.opacity(0.22),lineWidth:item == selected ? 2 : 1))
                                }.buttonStyle(.plain).accessibilityAddTraits(item == selected ? .isSelected : [])
                            }
                        }
                        Text(selected.detail).font(.subheadline).foregroundStyle(.secondary)
                        Button("Далі"){choose(selected)}.buttonStyle(Primary())
                        Button("Відновити з файлу"){restore=true}.font(.headline).frame(minHeight:36)
                        Button("Продовження означає згоду з Умовами користування та Політикою конфіденційності"){policy=true}
                            .font(.footnote).multilineTextAlignment(.center)
                    }.padding(18)
                }.frame(height:height).background(Color(uiColor:.systemBackground),in:UnevenRoundedRectangle(topLeadingRadius:30,topTrailingRadius:30))
            }
        }.background(Color(uiColor:.systemBackground).ignoresSafeArea())
        .sheet(isPresented:$policy){ Policies() }
        .sheet(isPresented:$restore){ RestoreCourse(course:selected,library:library) { choose(selected) } }
    }
}
struct RestoreCourse: View {
    let course: Course
    let library: Library
    let finish: ()->Void
    @StateObject private var study: Study
    init(course:Course,library:Library,finish:@escaping ()->Void) {
        self.course=course; self.library=library; self.finish=finish
        _study=StateObject(wrappedValue: Study(course))
    }
    var body: some View {
        NavigationStack {
            StudyPanel(library:library,backupOnly:true).environmentObject(study).environment(\.guideStudy,study)
                .toolbar { Button("До курсу",action:finish) }
        }
    }
}

struct Primary: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.font(.headline).foregroundStyle(.white)
            .frame(maxWidth: .infinity).padding()
            .background(Color(ink:0x2F7359), in: RoundedRectangle(cornerRadius: 18))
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
        Dashboard(library: library, course: course, change: change).environmentObject(study).environment(\.guideStudy,study)
    }
}

struct PageTitle: View {
    let title: String
    var course: Course?
    var body: some View {
        HStack {
            VStack(alignment:.leading,spacing:3) {
                Text(title).font(.system(.largeTitle,design:.default,weight:.heavy)).minimumScaleFactor(0.75)
                if let course { Text(course.name+" · "+course.detail).font(.footnote).foregroundStyle(.secondary) }
            }
            Spacer()
            NavigationLink { SettingsPage() } label: {
                Image(systemName:"gearshape").font(.title3).frame(width:44,height:44).panel(22)
            }.accessibilityLabel("Налаштування")
        }.padding(.leading,4)
    }
}
struct CourseAction: View {
    let title: String
    let detail: String
    var book = false
    var body: some View {
        HStack(spacing:14) {
            Image(systemName:book ? "book" : "play").font(.title2).frame(width:26)
            VStack(alignment:.leading,spacing:4) {
                Text(title).font(.system(.title3,weight:.bold)).minimumScaleFactor(0.75)
                Text(detail).font(.footnote).foregroundStyle(Color(ink:0xF4F6F5))
            }
            Spacer(minLength:0)
        }.multilineTextAlignment(.leading).foregroundStyle(.white)
            .padding(.horizontal,18).padding(.vertical,10).frame(minHeight:72)
            .background(Color(ink: book ? 0x39494F : 0x2F7359),in:RoundedRectangle(cornerRadius:20))
    }
}
struct Dashboard: View {
    let library: Library
    let course: Course
    let change: () -> Void
    @EnvironmentObject private var study: Study
    @State private var reading = false
    @State private var switching = false
    @AppStorage("course") private var choice = ""
    private var lessons: [Lesson] { course == .boat ? library.water : library.road }
    private var pool: [Question] { library.pool(course) }
    private var index: Int { lessons.indices.contains(study.data.lesson) ? study.data.lesson : 0 }
    var body: some View {
        TabView {
            NavigationStack {
                ScrollView {
                    VStack(spacing:12) {
                        PageTitle(title:"Старт ПДР")
                        hero
                        plan
                        HomeTiles(library:library,course:course)
                    }.padding(.horizontal,16).padding(.vertical,12)
                }.background(Backdrop()).toolbar(.hidden,for:.navigationBar)
                    .navigationDestination(isPresented:$reading) {
                        Reader(library:library,course:course,lessons:lessons,index:$study.data.lesson)
                    }
            }.tabItem { Label("Головна",systemImage:"house.fill") }
            NavigationStack { ExamStart(library:library,course:course) }
                .tabItem { Label(course == .boat ? "Тест":"Іспит",systemImage:"timer") }
            NavigationStack { ProfilePage(library:library,course:course) }
                .tabItem { Label("Профіль",systemImage:"person.fill") }
        }.environment(\.sharedLibrary,library)
        .confirmationDialog("Тип транспорту",isPresented:$switching,titleVisibility:.visible) {
            ForEach(Course.allCases) { item in Button(item.fullName+" · "+item.detail){choice=item.id} }
        }
    }
    private var hero: some View {
        VStack(spacing:10) {
            SceneArt(course:course)
            VStack(spacing:0) {
                Button { switching = true } label: {
                    HStack(spacing:5) {
                        Text(course.fullName+" · "+course.detail.prefix(1).lowercased()+String(course.detail.dropFirst()))
                        Image(systemName:"chevron.down")
                        Spacer()
                    }.font(.footnote.weight(.semibold)).frame(minHeight:48).padding(.horizontal,6)
                }
                nextLesson
            }
            NavigationLink {
                ContentsPage(library:library,course:course)
            } label: {
                let count = lessons.count
                let subtitle = course == .boat ? "\(count) уроків" : (study.data.read.isEmpty ? "\(count) розділи" : "Прочитано \(study.data.read.count) із \(count)")
                CourseAction(title: course == .boat ? "Уроки" : "Теорія ПДР",detail:subtitle,book:true)
            }
        }.buttonStyle(.plain).padding(10).panel(24)
    }
    @ViewBuilder private var nextLesson: some View {
        let lesson=lessons[index]
        let remaining=library.exercises(for:lesson,course:course).filter { !study.data.learned.contains($0.id) }
        let read=study.data.read.contains(lesson.id)
        let unread=lessons.firstIndex { !study.data.read.contains($0.id) }
        let target=read && remaining.isEmpty ? (unread ?? 0) : index
        let item=lessons[target]
        let detail=(course == .boat ? "Урок " : "Розділ ") + String(item.id) + ". " + item.title
        if let pending=study.data.practice, !pending.ids.isEmpty {
            let bank=Dictionary(uniqueKeysWithValues:pool.map { ($0.id,$0) })
            NavigationLink {
                Quiz(library:library,questions:pending.ids.compactMap {bank[$0]},resume:pending)
            } label: { CourseAction(title:"Продовжити вправу",detail:"Відповідей: \(pending.answers.count) із \(pending.ids.count)") }
        } else if read && !remaining.isEmpty {
            NavigationLink { Quiz(library:library,questions:Array(remaining.prefix(10))) }
                label: { CourseAction(title:"Закріпити тему",detail:detail) }
        } else if unread == nil && course != .boat {
            if let q=pool.first(where:{!study.data.learned.contains($0.id)}),let topic=library.topics.first(where:{$0.id == q.topicId}) {
                NavigationLink { TopicPractice(library:library,title:topic.title,items:pool.filter{$0.topicId==topic.id}) }
                    label: { CourseAction(title:"Опрацювати інші теми",detail:topic.title) }
            } else {
                NavigationLink { ExamStart(library:library,course:course) }
                    label: { CourseAction(title:"Пройти пробний іспит",detail:"20 питань, 20 хвилин") }
            }
        } else {
            let action = unread == nil ? "Повторити курс" : read ? "Наступна тема" : (index == 0 && study.data.read.isEmpty ? "Почати навчання" : "Продовжити навчання")
            Button { study.data.lesson=target; reading=true }
                label: { CourseAction(title:action,detail:detail) }
        }
    }
    @ViewBuilder private var plan: some View {
        if course == .boat {
            NavigationLink { ContentsPage(library:library,course:course) } label: {
                row("Курс · Пройдено \(study.data.read.count) із \(lessons.count) уроків","sailboat")
            }.panel()
        } else if study.data.closedPlan != true || !study.data.mistakes.isEmpty {
            VStack(spacing:0) {
                if study.data.closedPlan != true {
                    HStack(spacing:0) {
                        NavigationLink { StudyPlan(library:library) } label: {
                            if let date=study.data.examDate {
                                row("План до іспиту · "+date.formatted(date:.numeric,time:.omitted),"calendar")
                            } else { row("Додати дату іспиту","calendar") }
                        }
                        if study.data.examDate != nil {
                            Button { study.data.closedPlan=true } label: { Image(systemName:"xmark.circle.fill").frame(width:44,height:44) }.accessibilityLabel("Закрити план")
                        }
                    }
                }
                if !study.data.mistakes.isEmpty {
                    if study.data.closedPlan != true { Divider() }
                    NavigationLink { Quiz(library:library,questions:pool.filter{study.data.mistakes.contains($0.id)}) }
                        label: { row("Опрацювати помилки · \(study.data.mistakes.count)","arrow.clockwise") }
                }
            }.panel().overlay(RoundedRectangle(cornerRadius:20).stroke(Color(ink:0xF2877A).opacity(0.2)))
        }
    }
    private func row(_ title:String,_ icon:String)->some View {
        HStack(spacing:12) {
            Image(systemName:icon).frame(width:36,height:36).background(Color(ink:0x2F7359).opacity(0.12),in:RoundedRectangle(cornerRadius:12))
            Text(title).font(.headline).foregroundStyle(Color.primary)
            Spacer()
            Image(systemName:"chevron.right").font(.footnote)
        }.padding(.horizontal,16).frame(minHeight:60)
    }
}
struct ContentsPage: View {
    let library:Library
    let course:Course
    @EnvironmentObject private var study:Study
    @State private var reading=false
    var body:some View {
        let lessons=course == .boat ? library.water : library.road
        List {
            Section {
                NavigationLink("Довідник"){ReferenceList(course:course)}
                if course != .car { NavigationLink("Уроки зі схемами"){Guide(mode:"course",course:course)} }
            }
            Section(course == .boat ? "Уроки" : "Розділи ПДР") {
                ForEach(lessons){ lesson in
                    Button { study.data.lesson=lesson.id-1;reading=true } label: {
                        HStack {
                            Text(String(lesson.id)).bold().frame(width:32)
                            Text(lesson.title).foregroundStyle(Color.primary)
                            Spacer()
                            if study.data.read.contains(lesson.id){ Image(systemName:"checkmark.circle.fill") }
                        }
                    }
                }
            }
        }.navigationTitle(course == .boat ? "Уроки":"Теорія ПДР")
            .navigationDestination(isPresented:$reading){Reader(library:library,course:course,lessons:lessons,index:$study.data.lesson)}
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
    @AppStorage("reader.size") private var size = 18
    @AppStorage("reader.mode") private var mode = 0
    @AppStorage("reader.pages") private var pages = false
    @State private var visible:Int?
    private var lesson: Lesson { lessons[index] }
    private var paper:ColorScheme { mode == 1 ? .light : mode == 2 ? .dark : scheme }
    private var current:Int { min(max(0,visible ?? study.data.positions?[lesson.id] ?? 0),max(0,lesson.paragraphs.count-1)) }
    private func move(_ i:Int) {
        guard lesson.paragraphs.indices.contains(i) else {return}
        visible=i
    }
    @ViewBuilder private func paragraph(_ i:Int) -> some View {
        VStack(alignment:.leading,spacing:12) {
                    Text(lesson.paragraphs[i]).font(.custom("Helvetica Neue",size:CGFloat(size),relativeTo:.body)).lineSpacing(5).textSelection(.enabled)
                    if course != .boat {
                        ForEach(library.illustrations[String(lesson.paragraphs[i].prefix { !$0.isWhitespace })] ?? [], id: \.file) { art in
                            let file = "pdr/ill/" + art.file + (paper == .dark ? "_D.webp" : "_L.webp")
                            if let image = UIImage(contentsOfFile: library.root.appendingPathComponent(file).path) {
                                Image(uiImage: image).resizable().scaledToFit().accessibilityLabel(art.caption)
                                Text(art.caption).font(.caption).foregroundStyle(.secondary)
                            }
                        }
                    }
                
        }.frame(maxWidth:.infinity,alignment:.leading)
    }
    private var settings:some View {
        Menu {
            Picker("Розмір тексту",selection:$size) {
                ForEach([16,18,20,22,26,30],id:\.self){ n in Text("\(n)").tag(n) }
            }
            Picker("Оформлення",selection:$mode) {
                Text("Системне").tag(0)
                Text("Світле").tag(1)
                Text("Темне").tag(2)
            }
            Toggle("По абзацах",isOn:$pages)
            Button("На початок"){move(0)}
        } label:{Label("Читання",systemImage:"textformat.size")}
    }
    var body: some View {
        let items = library.exercises(for: lesson, course: course)
        let total = lesson.paragraphs.count
        ScrollView {
            VStack(alignment:.leading,spacing:22) {
                Text(lesson.title).font(.title.bold())
                HStack {
                    Button("Слухати") { voice.speak(lesson.paragraphs.dropFirst(current).joined(separator:" ")) }
                    Spacer()
                    Button("Зупинити") { voice.speak("") }
                }
                if pages && total > 0 {
                    paragraph(current).id(current)
                } else {
                    LazyVStack(alignment:.leading,spacing:22) {
                        ForEach(lesson.paragraphs.indices,id:\.self){ i in paragraph(i).id(i) }
                    }.scrollTargetLayout()
                }
                if !pages || current+1 >= total {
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
                    Button("Наступна тема") { voice.speak(""); study.data.read.insert(lesson.id); visible = nil; index += 1 }.buttonStyle(Primary())
                } else {
                    NavigationLink("Усі теми для практики") {
                        Topics(library: library, questions: library.pool(course))
                    }
                }
                }
            }.padding()
        }
        .scrollPosition(id:Binding<Int?>(get:{pages ? nil : visible},set:{if !pages,let i=$0 {move(i)}}))
        .id(pages ? current : -1)
        .safeAreaInset(edge:.bottom) {
            if pages && total>0 {
                HStack {
                    Button("Назад"){move(current-1)}.disabled(current==0)
                    Spacer()
                    Text("\(current+1) / \(total)").monospacedDigit()
                    Spacer()
                    Button("Далі"){move(current+1)}.disabled(current+1>=total)
                }.padding().background(.bar)
            }
        }
        .onAppear { if let i=study.data.positions?[lesson.id] {move(i)} }
        .onChange(of:visible) { _, value in
            if let value,lesson.paragraphs.indices.contains(value),study.data.positions?[lesson.id] != value {
                var positions=study.data.positions ?? [:]
                positions[lesson.id]=value
                study.data.positions=positions
            }
        }
        .id(lesson.id)
        .onDisappear {voice.speak("")}
        .background(Color(uiColor:.systemBackground))
        .environment(\.colorScheme,paper)
        .navigationTitle("Урок \(lesson.id) з \(lessons.count)")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar { ToolbarItem(placement:.topBarTrailing){settings} }
        .toolbar(.hidden,for:.tabBar)
    }
}

struct Topics: View {
    @State private var search = ""
    let library: Library
    let questions: [Question]
    var body: some View {
        let grouped = Dictionary(grouping: questions, by: \.topicId)
        List(library.topics.filter { search.isEmpty || ($0.number+" "+$0.title).localizedCaseInsensitiveContains(search) }) { topic in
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
        }.navigationTitle("Усі питання").searchable(text:$search,prompt:"Номер або назва теми")
    }
}

struct HomeTiles: View {
    let library:Library
    let course:Course
    @EnvironmentObject private var study:Study
    @Environment(\.colorScheme) private var scheme
    @State private var editing=false
    @State private var original=[String]()
    @AppStorage("tip.closed") private var closed=false
    private var all:[String] { course == .boat ? ["water","books","saved","dict","car"] : ["list","sit","dice","dict","saved","car"] }
    private var keys:[String] {
        let current=(study.data.order ?? []).filter{all.contains($0)}
        guard Set(current).count == current.count else {return all}
        return current+all.filter{!current.contains($0)}
    }
    private var large:Int { course == .boat ? 2 : 4 }
    private var questions:[Question]{library.pool(course)}
    private var due:[Question]{questions.filter{(study.data.due[$0.id] ?? .distantFuture) <= Date()}}
    private var names:[String:String] {
        ["list":"Усі питання","sit":"Ситуації в 3D","dice":"20 випадкових","dict":course == .boat ? "Словник":"Словник водія","saved":"Збережене","car":course == .car ? "Будова авто":course == .boat ? "Будова судна":"Будова мотоцикла","water":"Знаки","books":"Довідник","rep":"Повторення"]
    }
    private func caption(_ k:String)->String {
        switch k {
        case "list":return "\(questions.count) питань"
        case "sit":return "Перехрестя, кільце, обгін"
        case "dice":return "Швидка розминка"
        case "dict":return "Терміни простими словами"
        case "car":return course == .car ? "ДВЗ та електромобіль":""
        case "saved":return study.data.saved.isEmpty ? "Поки порожньо":"Збережено · \(study.data.saved.count)"
        case "rep":return due.isEmpty ? (study.data.due.isEmpty ? "Поки порожньо":"На сьогодні все повторено") : "На сьогодні · \(due.count)"
        case "water":return "Додатки 4 і 5"
        default:return "2 документи"
        }
    }
    private func start(){original=keys;closed=true;editing=true}
    private func move(_ key:String,_ step:Int){
        var items=keys
        guard let i=items.firstIndex(of:key),items.indices.contains(i+step) else {return}
        items.swapAt(i,i+step)
        withAnimation {study.data.order=items}
    }
    var body:some View {
        VStack(alignment:.leading,spacing:12) {
            if !closed {
                HStack {
                    Button(action:start) {
                        HStack(spacing:14) {
                            Image(systemName:"square.grid.2x2.fill").font(.largeTitle).foregroundStyle(Color(ink:0x879FD9))
                            VStack(alignment:.leading,spacing:3) {
                                Text("Головна на свій смак").font(.headline)
                                Text("Утримання плитки змінює порядок").font(.caption).foregroundStyle(.secondary)
                            }
                        }.frame(maxWidth:.infinity,alignment:.leading)
                    }.buttonStyle(.plain)
                    Button {closed=true} label:{ Image(systemName:"xmark.circle.fill").frame(width:36,height:36) }.foregroundStyle(.secondary).accessibilityLabel("Закрити підказку")
                }.padding(12).panel()
            }
            HStack {
                Text("НАВЧАННЯ").font(.footnote.bold()).foregroundStyle(.secondary)
                Spacer()
                if editing {
                    Button("Скасувати"){study.data.order=original;editing=false}
                    Button("Готово"){editing=false}.bold()
                }
            }.padding(.top,4)
            LazyVGrid(columns:[GridItem(.flexible()),GridItem(.flexible())],spacing:10) {
                ForEach(Array(keys.prefix(large)),id:\.self){ key in tile(key,true) }
            }
            if course != .boat {tile("rep",false).panel()}
            Text("ДОДАТКОВО").font(.footnote.bold()).foregroundStyle(.secondary)
            VStack(spacing:0) {
                ForEach(Array(keys.dropFirst(large)),id:\.self){ key in
                    tile(key,false)
                    if key != keys.last {Divider().padding(.leading,68)}
                }
            }.panel()
        }
    }
    @ViewBuilder private func tile(_ key:String,_ big:Bool)->some View {
        if editing && key != "rep" {
            VStack {
                Text(names[key] ?? key).font(.headline)
                HStack {
                    Button {move(key,-1)} label:{Image(systemName:"arrow.left").frame(width:44,height:44)}.disabled(key == keys.first)
                    Button {move(key,1)} label:{Image(systemName:"arrow.right").frame(width:44,height:44)}.disabled(key == keys.last)
                }
            }.padding(10).frame(maxWidth:.infinity).panel()
            .draggable(key).dropDestination(for:String.self){ values,_ in
                guard let value=values.first,let a=keys.firstIndex(of:value),let b=keys.firstIndex(of:key) else{return false}
                move(value,b-a);return true
            }
        } else {
            NavigationLink { destination(key) } label: { face(key,big) }
                .buttonStyle(.plain)
                .simultaneousGesture(LongPressGesture(minimumDuration:0.55).onEnded{_ in if key != "rep"{start()}})
        }
    }
    private func face(_ key:String,_ big:Bool)->some View {
        let dark=scheme == .dark
        let asset="tile_ill_"+(key == "books" ? "list":key)+(dark ? "_dark":"")
        let layout=big ? AnyLayout(VStackLayout(alignment:.leading,spacing:5)):AnyLayout(HStackLayout(spacing:12))
        return layout {
            if let file=Bundle.main.path(forResource:asset,ofType:"webp"),let img=UIImage(contentsOfFile:file){
                Image(uiImage:img).resizable().scaledToFit().frame(width:big ? 58:44,height:big ? 58:44)
            } else {Image(systemName:"water.waves").font(.title).frame(width:50,height:58)}
            VStack(alignment:.leading,spacing:3) {
                Text(names[key] ?? key).font(.headline)
                if !caption(key).isEmpty{Text(caption(key)).font(.caption).opacity(0.8)}
            }.frame(maxWidth:.infinity,alignment:.leading)
            if !big{Image(systemName:"chevron.right").font(.footnote).foregroundStyle(.secondary)}
        }.padding(.horizontal,14).padding(.vertical,12).frame(maxWidth:.infinity,minHeight:big ? 146:68,alignment:.leading)
            .foregroundStyle(big ? Color(ink:dark ? 0xDCE4F7:0x3D2B19) : Color.primary)
            .background(big ? Color(ink:dark ? 0x666D7C:0xE9D9C8):Color.clear,in:RoundedRectangle(cornerRadius:20))
    }
    @ViewBuilder private func destination(_ key: String) -> some View {
        switch key {
        case "rep": if due.isEmpty { StudyPanel(library:library) } else { Quiz(library:library,questions:due) }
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
        let left = items.filter { !study.data.learned.contains($0.id) && !study.data.mistakes.contains($0.id) }
        let wrong = items.filter { study.data.mistakes.contains($0.id) }
        List {
            Text(title).font(.title2.bold())
            NavigationLink("Усі питання · " + String(items.count)) { Quiz(library: library, questions: items) }
            if items.count > 10 {
                NavigationLink("10 випадкових") { Quiz(library: library, questions: Array(items.shuffled().prefix(10))) }
            }
            if !left.isEmpty {
                NavigationLink("Нові питання · " + String(left.count)) { Quiz(library: library, questions: left) }
            }
            if !wrong.isEmpty {
                NavigationLink("Помилки · " + String(wrong.count)) { Quiz(library: library, questions: wrong) }
            }
        }.navigationTitle("Практика за темою")
    }
}
private struct SharedLibraryKey:EnvironmentKey {
    static var defaultValue:Library? {nil}
}
extension EnvironmentValues {
    var sharedLibrary:Library? {
        get {self[SharedLibraryKey.self]}
        set {self[SharedLibraryKey.self]=newValue}
    }
}
struct SettingsPage:View {
    @Environment(\.sharedLibrary) private var library
    @EnvironmentObject private var study:Study
    @AppStorage("theme") private var theme="system"
    @AppStorage("course") private var choice=""
    var body:some View {
        Form {
            Section("Тип транспорту") {
                Picker("Курс",selection:$choice) {
                    ForEach(Course.allCases){ course in Text(course.fullName).tag(course.id) }
                }
            }
            Section("Оформлення"){
                Picker("Оформлення",selection:$theme){
                    Text("Системне").tag("system")
                    Text("Світле").tag("light")
                    Text("Темне").tag("dark")
                }.pickerStyle(.segmented)
            }
            Reminder()
            if let library {
                Section {
                    if study.course != .boat {NavigationLink("План підготовки"){StudyPlan(library:library)}}
                    NavigationLink("Резервна копія"){StudyPanel(library:library,backupOnly:true)}
                    NavigationLink("Як користуватися"){CourseTour(course:study.course)}
                    NavigationLink("Про базу питань"){SourceList(library:library,course:study.course)}
                    NavigationLink("Умови й конфіденційність"){Policies()}
                }
            }
        }.navigationTitle("Налаштування")
    }
}
struct ProfilePage:View {
    let library:Library
    let course:Course
    @EnvironmentObject private var study:Study
    var body:some View {
        let d=study.data
        let bank=library.pool(course)
        let covered=d.learned.union(d.mistakes).count
        let finished=d.attempts.filter{$0.interrupted != true}
        let reviews=d.due.filter{$0.value <= Date()}.count
        let correct=d.rightCount ?? 0
        let count=d.answerCount ?? 0
        ScrollView {
            VStack(alignment:.leading,spacing:14) {
                PageTitle(title:"Профіль",course:course)
                HStack(spacing:16) {
                    let ratio=course == .boat ? Double(d.read.count)/Double(max(1,library.water.count)) : ((Double(study.readiness(bank.count).filter{$0.isNumber}) ?? 0)/100)
                    ZStack {
                        Circle().stroke(Color.secondary.opacity(0.16),lineWidth:9)
                        Circle().trim(from:0,to:CGFloat(min(1,ratio))).stroke(Color(ink:0x2F7359),style:StrokeStyle(lineWidth:9,lineCap:.round)).rotationEffect(.degrees(-90))
                        Text(course == .boat ? "\(d.read.count)/\(library.water.count)" : finished.isEmpty ? "—":study.readiness(bank.count)).font(.title3.bold())
                    }.frame(width:88,height:88)
                    VStack(alignment:.leading,spacing:5) {
                        Text(course == .boat ? "Курс" : "Індекс підготовки").font(.headline)
                        Text(course == .boat ? "Пройдено уроків" : finished.isEmpty ? "Після першого пробного іспиту" : "Останні іспити й охоплення питань").font(.subheadline).foregroundStyle(.secondary)
                    }
                    Spacer()
                }.padding(20).panel()
                Text("ПРОГРЕС").font(.footnote.bold()).foregroundStyle(.secondary)
                VStack(spacing:14) {
                    LabeledContent("Охоплено питань",value:"\(covered) із \(bank.count)")
                    Divider()
                    LabeledContent("Точність відповідей",value:count == 0 ? "—":String(Int(Double(correct)/Double(count)*100))+"%")
                    Divider()
                    LabeledContent(course == .boat ? "Складено тестів":"Складено пробних іспитів",value:"\(finished.filter{$0.passed}.count) із \(finished.count)")
                    Divider()
                    LabeledContent("На повторення",value:String(reviews))
                }.padding(18).panel()
                VStack(alignment:.leading,spacing:18){
                    NavigationLink("Прогрес і повторення"){StudyPanel(library:library)}
                    if course != .boat { NavigationLink("План до іспиту"){StudyPlan(library:library)} }
                    NavigationLink(course == .boat ? "Уроки":"Розділи ПДР"){ContentsPage(library:library,course:course)}
                    NavigationLink("Довідник"){ReferenceList(course:course)}
                }.frame(maxWidth:.infinity,alignment:.leading).padding(18).panel()
            }.padding(16)
        }.background(Backdrop()).toolbar(.hidden,for:.navigationBar)
    }
}
