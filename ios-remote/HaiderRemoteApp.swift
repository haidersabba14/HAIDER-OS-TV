import SwiftUI
import UIKit
import Network

@main
struct HaiderRemoteApp: App {
    var body: some Scene {
        WindowGroup { RemoteView() }
    }
}

struct RemoteView: View {
    @AppStorage("receiverIP") private var ip = ""
    @AppStorage("receiverPin") private var pin = ""
    @State private var status = "اربط الآيفون بالمستقبل"
    @State private var isSending = false
    @State private var showSettings = false
    @State private var showHelp = false
    @StateObject private var discovery = ReceiverDiscovery()

    private let background = Color(red: 0.018, green: 0.035, blue: 0.075)
    private let panel = Color(red: 0.045, green: 0.085, blue: 0.145)
    private let accent = Color(red: 0.27, green: 0.82, blue: 0.94)
    private let muted = Color(red: 0.61, green: 0.72, blue: 0.82)

    var body: some View {
        ZStack {
            background.ignoresSafeArea()
            ScrollView {
                VStack(spacing: 22) {
                    header

                    HStack(spacing: 10) {
                        Circle()
                            .fill(status == "تم إرسال الأمر" ? Color.green : accent)
                            .frame(width: 9, height: 9)
                        Text(status)
                            .font(.system(size: 13, weight: .medium))
                            .foregroundStyle(.white)
                            .lineLimit(2)
                        Spacer(minLength: 0)
                        if isSending {
                            ProgressView().tint(accent)
                        }
                    }
                    .padding(15)
                    .background(panel, in: RoundedRectangle(cornerRadius: 17))

                    HStack(spacing: 12) {
                        utilityButton("house.fill", title: "الرئيسية", command: "HOME")
                        utilityButton("arrow.uturn.backward", title: "رجوع", command: "BACK")
                    }

                    VStack(spacing: 10) {
                        directionButton("chevron.up", command: "UP")
                        HStack(spacing: 10) {
                            directionButton("chevron.left", command: "LEFT")
                            Button { send("OK") } label: {
                                Text("OK")
                                    .font(.system(size: 25, weight: .black, design: .rounded))
                                    .foregroundStyle(background)
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 82)
                                    .background(
                                        LinearGradient(colors: [Color(red: 0.88, green: 0.97, blue: 1.0), accent],
                                                       startPoint: .topLeading, endPoint: .bottomTrailing),
                                        in: RoundedRectangle(cornerRadius: 23)
                                    )
                            }
                            .buttonStyle(.plain)
                            .disabled(isSending)
                            directionButton("chevron.right", command: "RIGHT")
                        }
                        directionButton("chevron.down", command: "DOWN")
                    }
                    .padding(16)
                    .background(panel, in: RoundedRectangle(cornerRadius: 30))
                    .overlay(RoundedRectangle(cornerRadius: 30).stroke(accent.opacity(0.16), lineWidth: 1))

                    HStack(spacing: 12) {
                        utilityButton("speaker.plus.fill", title: "رفع الصوت", command: "VOLUME_UP")
                        utilityButton("speaker.minus.fill", title: "خفض الصوت", command: "VOLUME_DOWN")
                    }

                    Button { discovery.start(); status = "جاري البحث عن الرسيفر على Wi-Fi..." } label: {
                        Label("البحث التلقائي عن الرسيفر", systemImage: "dot.radiowaves.left.and.right")
                            .font(.system(size: 15, weight: .semibold))
                            .foregroundStyle(accent)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 16)
                            .background(panel, in: RoundedRectangle(cornerRadius: 18))
                    }
                    .buttonStyle(.plain)
                    .onChange(of: discovery.foundIP) { newIP in
                        if let newIP { ip = newIP; status = "تم العثور على الرسيفر: \(newIP)"; discovery.stop() }
                    }

                    Button { showSettings = true } label: {
                        Label("إعدادات الاتصال", systemImage: "wifi")
                            .font(.system(size: 15, weight: .semibold))
                            .foregroundStyle(accent)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 16)
                            .background(panel, in: RoundedRectangle(cornerRadius: 18))
                    }
                    .buttonStyle(.plain)


                    Button { showHelp = true } label: {
                        Label("دليل الاستخدام والميزات", systemImage: "questionmark.circle")
                            .font(.system(size: 14, weight: .semibold))
                            .foregroundStyle(muted)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 12)
                    }
                    .buttonStyle(.plain)

                    Text("يجب تثبيت HAIDER Remote Receiver APK على الرسيفر، وأن يكون الآيفون والرسيفر على شبكة Wi-Fi نفسها.")
                        .font(.footnote)
                        .multilineTextAlignment(.center)
                        .foregroundStyle(muted)
                        .padding(.horizontal, 8)
                }
                .padding(20)
            }
        }
        .preferredColorScheme(.dark)
        .sheet(isPresented: $showSettings) { settingsSheet }
        .sheet(isPresented: $showHelp) { helpSheet }
    }

    private var header: some View {
        HStack(alignment: .center) {
            VStack(alignment: .leading, spacing: 3) {
                Text("HAIDER")
                    .font(.system(size: 14, weight: .medium, design: .rounded))
                    .tracking(6)
                    .foregroundStyle(accent)
                Text("REMOTE")
                    .font(.system(size: 34, weight: .black, design: .rounded))
                    .foregroundStyle(.white)
                Text("TV CONTROL")
                    .font(.system(size: 10, weight: .semibold))
                    .tracking(3)
                    .foregroundStyle(muted)
            }
            Spacer()
            Image(systemName: "dot.radiowaves.left.and.right")
                .font(.system(size: 25, weight: .medium))
                .foregroundStyle(accent)
                .frame(width: 62, height: 62)
                .background(panel, in: RoundedRectangle(cornerRadius: 20))
                .overlay(RoundedRectangle(cornerRadius: 20).stroke(accent.opacity(0.25), lineWidth: 1))
        }
        .padding(.vertical, 8)
    }


    private var helpSheet: some View {
        NavigationStack {
            List {
                Section("التحكم") {
                    Label("لوحة الاتجاهات: تحريك التحديد", systemImage: "arrow.up.left.and.arrow.down.right")
                    Label("لوحة اللمس: اسحب للاتجاه واضغط للاختيار", systemImage: "hand.draw")
                    Label("HOME و BACK: الرئيسية والرجوع", systemImage: "house")
                    Label("VOL + و VOL −: مستوى الصوت", systemImage: "speaker.wave.2")
                }
                Section("الاتصال") {
                    Text("ثبّت HAIDER Remote Receiver APK على رسيفر Android وافتحه، ثم استخدم عنوان IP ورمز الاقتران الظاهرين على الشاشة. يجب أن يكون الجهازان على شبكة Wi-Fi نفسها.")
                    Text("إذا انقطع الاتصال، تأكد أن المستقبل ما زال مفعّلاً وأن عنوان IP لم يتغير.")
                }
                Section("حدود المستقبل الحالي") {
                    Text("يدعم المستقبل أوامر التنقل والاختيار والصوت فقط. لا يدعم حالياً زر الطاقة أو كتم الصوت أو لوحة مفاتيح لإدخال النصوص أو التحكم بأجهزة HDMI.")
                }
            }
            .navigationTitle("دليل HAIDER Remote")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("إغلاق") { showHelp = false }
                }
            }
        }
        .preferredColorScheme(.dark)
    }

    private var settingsSheet: some View {
        NavigationStack {
            Form {
                Section("بيانات المستقبل") {
                    TextField("عنوان IP للتلفزيون", text: $ip)
                        .keyboardType(.numbersAndPunctuation)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                    SecureField("رمز الاقتران (6 أرقام)", text: $pin)
                        .keyboardType(.numberPad)
                }
                Section {
                    Button("حفظ واختبار الاتصال") {
                        showSettings = false
                        send("HOME")
                    }
                    .foregroundStyle(accent)
                    Text("اعرض شاشة Phone Remote على التلفزيون وخذ منها عنوان IP ورمز الاقتران الفعليين. لا تستخدم عنواناً أو رمزاً تخمينياً.")
                        .font(.footnote)
                }
                Section("معلومات") {
                    Text("العنوان: http://TV_IP:8765/command")
                    Text("الأوامر: UP · DOWN · LEFT · RIGHT · OK · BACK · HOME · VOLUME_UP · VOLUME_DOWN")
                        .font(.footnote)
                }
            }
            .navigationTitle("إعداد الريموت")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("إغلاق") { showSettings = false }
                }
            }
        }
        .preferredColorScheme(.dark)
    }

    private func directionButton(_ symbol: String, command: String) -> some View {
        Button { send(command) } label: {
            Image(systemName: symbol)
                .font(.system(size: 25, weight: .bold))
                .foregroundStyle(accent)
                .frame(maxWidth: .infinity)
                .frame(height: 70)
                .background(background, in: RoundedRectangle(cornerRadius: 21))
                .overlay(RoundedRectangle(cornerRadius: 21).stroke(accent.opacity(0.13), lineWidth: 1))
        }
        .buttonStyle(.plain)
        .disabled(isSending)
    }

    private func utilityButton(_ symbol: String, title: String, command: String) -> some View {
        Button { send(command) } label: {
            VStack(spacing: 9) {
                Image(systemName: symbol).font(.system(size: 21, weight: .semibold))
                Text(title).font(.system(size: 12, weight: .semibold))
            }
            .foregroundStyle(accent)
            .frame(maxWidth: .infinity)
            .frame(height: 76)
            .background(panel, in: RoundedRectangle(cornerRadius: 19))
            .overlay(RoundedRectangle(cornerRadius: 19).stroke(accent.opacity(0.13), lineWidth: 1))
        }
        .buttonStyle(.plain)
        .disabled(isSending)
    }

    private func send(_ command: String) {
        let cleanIP = ip.trimmingCharacters(in: .whitespacesAndNewlines)
        let cleanPIN = pin.trimmingCharacters(in: .whitespacesAndNewlines)

        guard cleanPIN.count == 6, cleanPIN.allSatisfy({ $0.isNumber }) else {
            status = "أدخل رمز الاقتران الصحيح من 6 أرقام"
            showSettings = true
            return
        }

        let parts = cleanIP.split(separator: ".")
        guard parts.count == 4,
              parts.allSatisfy({ part in
                  guard let value = Int(part) else { return false }
                  return (0...255).contains(value)
              }),
              let url = URL(string: "http://\(cleanIP):8765/command") else {
            status = "أدخل عنوان IP صحيحاً للمستقبل"
            showSettings = true
            return
        }

        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.timeoutInterval = 5
        request.setValue(cleanPIN, forHTTPHeaderField: "X-Haider-Token")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = try? JSONSerialization.data(withJSONObject: ["key": command])

        isSending = true
        status = "جاري إرسال الأمر..."
        URLSession.shared.dataTask(with: request) { _, response, error in
            DispatchQueue.main.async {
                isSending = false
                if let error {
                    status = "تعذر الاتصال بالمستقبل: \(error.localizedDescription)"
                } else if let http = response as? HTTPURLResponse, http.statusCode == 200 {
                    status = "تم إرسال الأمر"
                } else if let http = response as? HTTPURLResponse, http.statusCode == 401 || http.statusCode == 403 {
                    status = "رمز الاقتران غير صحيح"
                } else {
                    status = "لم يستجب المستقبل. تحقق من تشغيله والشبكة."
                }
            }
        }.resume()
    }
}


@MainActor
final class ReceiverDiscovery: ObservableObject {
    @Published var foundIP: String?
    private var browser: NWBrowser?
    private var connection: NWConnection?

    func start() {
        stop()
        foundIP = nil
        let params = NWParameters.tcp
        let next = NWBrowser(for: .bonjour(type: "_haiderremote._tcp.", domain: nil), using: params)
        browser = next
        next.browseResultsChangedHandler = { [weak self] results, _ in
            guard let self, let result = results.first(where: { item in
                if case let .service(name, _, _, _) = item.endpoint { return name == "HAIDER-REMOTE-RECEIVER" }
                return false
            }) else { return }
            let conn = NWConnection(to: result.endpoint, using: .tcp)
            self.connection = conn
            conn.stateUpdateHandler = { [weak self, weak conn] state in
                guard let self, let conn, case .ready = state,
                      let path = conn.currentPath,
                      case let .hostPort(host, _) = path.remoteEndpoint else { return }
                let value: String
                switch host {
                case .ipv4(let address): value = address.debugDescription
                case .ipv6(let address): value = address.debugDescription
                default: return
                }
                Task { @MainActor in self.foundIP = value }
            }
            conn.start(queue: .main)
        }
        next.start(queue: .main)
    }

    func stop() {
        browser?.cancel()
        browser = nil
        connection?.cancel()
        connection = nil
    }
}
