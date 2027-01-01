import AVFoundation
import SwiftUI
import WebKit

var simulatorCheck: Bool {
#if targetEnvironment(simulator)
    return ProcessInfo.processInfo.arguments.contains("-CheckGraphic")
#else
    return false
#endif
}

final class Voice: NSObject, ObservableObject, WKScriptMessageHandler {
    var saveProgress: ((String) -> Void)?
    let synth = AVSpeechSynthesizer()
    func speak(_ text: String) {
        synth.stopSpeaking(at: .immediate)
        guard !text.isEmpty else { return }
        let speech = AVSpeechUtterance(string: text)
        speech.voice = AVSpeechSynthesisVoice(language: "uk-UA")
        speech.rate = 0.48
        synth.speak(speech)
    }
    func userContentController(_ userContentController: WKUserContentController, didReceive message: WKScriptMessage) {
        if message.name == "learn", let json = message.body as? String {
            saveProgress?(json)
            return
        }
        if simulatorCheck && message.name == "diagnostic", let text = message.body as? String {
            let report = FileManager.default.temporaryDirectory.appendingPathComponent("graphic.txt")
            try? text.write(to: report, atomically: true, encoding: .utf8)
        } else if let text = message.body as? String { speak(text) }
    }
}

struct Guide: UIViewRepresentable {
    @Environment(\.guideStudy) private var study
    let mode: String
    let course: Course
    func makeCoordinator() -> Voice { Voice() }
    func makeUIView(context: Context) -> WKWebView {
        let config = WKWebViewConfiguration()
        config.userContentController.add(context.coordinator, name: "voice")
        if let study, mode != "cockpit" {
            let initial = study.data.interactions ?? "{}"
            if let data = initial.data(using:.utf8), let value = try? JSONSerialization.jsonObject(with:data) as? [String:Any],
               let json = try? JSONSerialization.data(withJSONObject:value), let safe = String(data:json,encoding:.utf8) {
                let state = WKUserScript(source:"window.studyState = "+safe+";",injectionTime:.atDocumentStart,forMainFrameOnly:true)
                config.userContentController.addUserScript(state)
            }
            context.coordinator.saveProgress = { [weak study] json in
                guard json.utf8.count < 200000 else { return }
                study?.data.interactions = json
            }
            config.userContentController.add(context.coordinator,name:"learn")
        }
        let bridge = """
        if (window !== window.top) {
            if(location.pathname.includes('/glossary3d/')){
                window.Android={onReady:()=>parent.postMessage('term-ready','*'),onFail:()=>parent.postMessage('term-failed','*')};
            }
            window.addEventListener('message', e => {
                if (e.source === window.parent && e.data?.type === 'vehicle') window.rz?.set(e.data.options);
            });
        }
        """
        config.userContentController.addUserScript(WKUserScript(source: bridge, injectionTime: .atDocumentStart, forMainFrameOnly: false))
        if simulatorCheck {
            config.userContentController.add(context.coordinator, name: "diagnostic")
            let probe = """
            setTimeout(() => {
                try {
                    document.querySelector('#app > div button').click();
                    document.querySelector('#app button.primary').click();
                    const c = document.querySelector('canvas');
                    const ctx = c.getContext('2d');
                    drawArt(ctx,320,240,'traffic',catalog.traffic[0].id,1,false,0,0,true);
                    const drawn = ctx.getImageData(0,0,320,240).data.some(x=>x>0);
                    webkit.messageHandlers.diagnostic.postMessage(drawn ? 'drawn' : 'empty');
                } catch(e) { webkit.messageHandlers.diagnostic.postMessage(String(e)); }
            }, 1200);
            """
            config.userContentController.addUserScript(WKUserScript(source: probe, injectionTime: .atDocumentEnd, forMainFrameOnly: true))
        }
        let view = WKWebView(frame: .zero, configuration: config)
        guard let root = Bundle.main.resourceURL else { return view }
        if mode == "cockpit" {
            view.isOpaque = false
            view.backgroundColor = .clear
            view.scrollView.isScrollEnabled = false
            view.scrollView.contentInsetAdjustmentBehavior = .never
        }
        let page = mode == "cockpit" ? "web/cockpit.html" : "web/index.html"
        var target = URLComponents(url: root.appendingPathComponent(page), resolvingAgainstBaseURL: false)
        target?.fragment = mode + "/" + course.art
        if let url = target?.url { view.loadFileURL(url, allowingReadAccessTo: root) }
        return view
    }
    func updateUIView(_ uiView: WKWebView, context: Context) {
        if mode == "cockpit" {
            uiView.evaluateJavaScript("window.selectCourse?.('\(course.art)')")
        }
    }
    static func dismantleUIView(_ uiView: WKWebView, coordinator: Voice) {
        coordinator.speak("")
        uiView.configuration.userContentController.removeScriptMessageHandler(forName: "voice")
        uiView.configuration.userContentController.removeScriptMessageHandler(forName: "diagnostic")
        uiView.configuration.userContentController.removeScriptMessageHandler(forName: "learn")
        uiView.stopLoading()
    }
}

struct ReferenceList: View {
    let course: Course
    var body: some View {
        List {
            if course != .boat {
                Section("Дорожній рух") {
                    link("Ситуації в 3D", "traffic", "view.3d")
                    link("Хто проїде першим?", "junction", "arrow.triangle.branch")
                    link("Дорожні знаки", "signs", "exclamationmark.triangle")
                    link("Розмітка", "markings", "road.lanes")
                    link("Регулювальник", "officer", "figure.stand")
                    link("Домедична допомога", "aid", "cross.case")
                }
            } else {
                link("Правила плавання", "books", "book")
                link("Знаки на воді", "water", "water.waves")
            }
            Section("Додатково") {
                link(course == .boat ? "Словник" : "Словник водія", "glossary", "text.book.closed")
                link(course == .boat ? "Будова судна" : "Огляд ТЗ", "overview", "gearshape.2")
                if course == .car {
                    link("Гальма та електромобіль", "car", "bolt.car")
                } else {
                    link(course == .boat ? "Уроки зі схемами" : "Курс мотоцикліста", "course", "play.rectangle")
                }
            }
        }.navigationTitle("Довідник")
    }

    private func link(_ title: String, _ mode: String, _ icon: String) -> some View {
        NavigationLink {
            Guide(mode: mode, course: course).navigationTitle(title).navigationBarTitleDisplayMode(.inline)
        } label: { Label(title, systemImage: icon) }
    }
}

private struct GuideStudyKey: EnvironmentKey { static var defaultValue: Study? { nil } }
extension EnvironmentValues {
    var guideStudy: Study? {
        get {self[GuideStudyKey.self]}
        set {self[GuideStudyKey.self]=newValue}
    }
}
