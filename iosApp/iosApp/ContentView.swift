import UIKit
import SwiftUI
import Shared

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Self.Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
            // Time, battery, signal and so on.
            .statusBarHidden()
            // The home indicator. iOS brings it back for a moment when the screen is touched.
            .persistentSystemOverlays(.hidden)
    }
}