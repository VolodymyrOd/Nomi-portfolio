import WidgetKit
import SwiftUI

// Home-screen widget: cards due today + streak.
//
// The Kotlin side (shared WidgetUpdater.ios.kt) writes a JSON snapshot into the
// shared App Group defaults on every review and app open; the app asks WidgetKit
// to reload timelines when it leaves the foreground. This extension only reads
// that snapshot — it never touches the app's database.
//
// Setup (one-time, in Xcode — see docs/widgets.md):
//  1. File → New → Target… → Widget Extension, name it "NomiWidget",
//     uncheck "Include Configuration App Intent".
//  2. Replace the generated NomiWidget.swift with this file.
//  3. Add the "App Groups" capability with group.com.nomi.app to BOTH the
//     iosApp target and the NomiWidget target.

private let appGroupId = "group.com.nomi.app"
private let snapshotKey = "widget_snapshot"

/// Mirrors the Kotlin WidgetSnapshot written by the shared module.
struct WidgetSnapshot: Codable {
    var dueToday: Int = 0
    var streakDays: Int = 0
    var reviewsToday: Int = 0
    var dailyTarget: Int = 0

    static func load() -> WidgetSnapshot {
        guard
            let json = UserDefaults(suiteName: appGroupId)?.string(forKey: snapshotKey),
            let data = json.data(using: .utf8),
            let snapshot = try? JSONDecoder().decode(WidgetSnapshot.self, from: data)
        else {
            return WidgetSnapshot()
        }
        return snapshot
    }
}

struct SnapshotEntry: TimelineEntry {
    let date: Date
    let snapshot: WidgetSnapshot
}

struct NomiTimelineProvider: TimelineProvider {
    func placeholder(in context: Context) -> SnapshotEntry {
        SnapshotEntry(date: .now, snapshot: WidgetSnapshot(dueToday: 12, streakDays: 5))
    }

    func getSnapshot(in context: Context, completion: @escaping (SnapshotEntry) -> Void) {
        completion(SnapshotEntry(date: .now, snapshot: WidgetSnapshot.load()))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<SnapshotEntry>) -> Void) {
        let entry = SnapshotEntry(date: .now, snapshot: WidgetSnapshot.load())
        // The snapshot only changes when the app writes a new one (which triggers a
        // reload), so a single entry refreshed after midnight covers day rollovers.
        let nextMidnight = Calendar.current.nextDate(
            after: .now, matching: DateComponents(hour: 0, minute: 5), matchingPolicy: .nextTime
        ) ?? .now.addingTimeInterval(6 * 60 * 60)
        completion(Timeline(entries: [entry], policy: .after(nextMidnight)))
    }
}

struct NomiWidgetView: View {
    let entry: SnapshotEntry

    var body: some View {
        HStack(spacing: 12) {
            stat(
                value: "\(entry.snapshot.dueToday)",
                label: String(localized: "due today"),
                color: Color(red: 0.30, green: 0.49, blue: 1.0)
            )
            stat(
                value: "\(entry.snapshot.streakDays) 🔥",
                label: String(localized: "day streak"),
                color: Color(red: 1.0, green: 0.62, blue: 0.04)
            )
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
        .containerBackground(.background, for: .widget)
    }

    private func stat(value: String, label: String, color: Color) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(value)
                .font(.system(size: 24, weight: .bold))
                .foregroundStyle(color)
                .minimumScaleFactor(0.6)
                .lineLimit(1)
            Text(label)
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

@main
struct NomiWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "NomiWidget", provider: NomiTimelineProvider()) { entry in
            NomiWidgetView(entry: entry)
        }
        .configurationDisplayName("Nomi")
        .description(String(localized: "Cards due today and your streak."))
        .supportedFamilies([.systemSmall, .systemMedium])
    }
}
