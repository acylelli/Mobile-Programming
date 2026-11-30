import SwiftUI

/// 앱 전체의 짧은 움직임(안드로이드 Motion.kt 와 같은 값).
/// 기기의 '동작 줄이기'를 켜면 위치 이동 없이 바로 보이거나 흐려지기만 한다.
enum Motion {
    /// 누르는 동안 줄어드는 크기
    static let pressScale: CGFloat = 0.97
    /// 나타나기(아래에서 살짝 올라오며 진해짐)
    static let appear = 0.32
    static let stagger = 0.045
    static var appearOffset: CGFloat { 12.dp }
    /// 노선 막대가 왼쪽부터 그려지는 시간
    static let reveal = 0.6
    /// 시작 화면이 걷히는 시각. 그 전에 그려진 화면의 나타나기 움직임은 이 시각까지 기다린다(SplashView 가 정함).
    static var revealAt = Date.distantPast
    /// 지금부터 시작 화면이 걷힐 때까지 남은 시간
    static var waitForSplash: Double { max(0, min(1.5, revealAt.timeIntervalSinceNow)) }
}

/// 누르는 동안 살짝 작아졌다가 놓으면 튕기듯 돌아온다(버튼·카드·줄).
struct PressStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? Motion.pressScale : 1)
            .animation(.spring(response: 0.25, dampingFraction: 0.55), value: configuration.isPressed)
    }
}

extension ButtonStyle where Self == PressStyle {
    static var press: PressStyle { PressStyle() }
}

/// 처음 보일 때 아래에서 살짝 올라오며 나타난다. index 번째 항목은 그만큼 늦게 시작해 차례로 보인다.
private struct AppearIn: ViewModifier {
    let index: Int
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var shown = false

    func body(content: Content) -> some View {
        content
            .opacity(shown ? 1 : 0)
            .offset(y: shown || reduceMotion ? 0 : Motion.appearOffset)
            .onAppear {
                guard !shown else { return }
                withAnimation(.timingCurve(0.4, 0, 0.2, 1, duration: Motion.appear).delay(Motion.waitForSplash + Double(index) * Motion.stagger)) { shown = true }
            }
    }
}

/// 처음 보일 때 왼쪽부터 오른쪽으로 그려진다(노선 막대).
private struct RevealFromStart: ViewModifier {
    let delay: Double
    @State private var progress: CGFloat = 0

    func body(content: Content) -> some View {
        content
            .mask(alignment: .leading) {
                GeometryReader { geo in Rectangle().frame(width: geo.size.width * progress) }
            }
            .onAppear {
                guard progress == 0 else { return }
                withAnimation(.timingCurve(0.4, 0, 0.2, 1, duration: Motion.reveal).delay(Motion.waitForSplash + delay)) { progress = 1 }
            }
    }
}

extension View {
    func appearIn(_ index: Int = 0) -> some View { modifier(AppearIn(index: index)) }
    func revealFromStart(delay: Double = 0) -> some View { modifier(RevealFromStart(delay: delay)) }
}
