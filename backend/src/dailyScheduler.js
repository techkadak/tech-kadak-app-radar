export function formatDateInTimezone(timezone = "Asia/Kolkata", date = new Date()) {
  const fmt = new Intl.DateTimeFormat("en-CA", {
    timeZone: timezone,
    year: "numeric",
    month: "2-digit",
    day: "2-digit"
  });
  return fmt.format(date);
}

export function ensureDaily10ForToday(db, timezone = "Asia/Kolkata") {
  const today = formatDateInTimezone(timezone);
  const existing = db.state.dailyCollections.find((c) => c.date === today);
  if (existing) return existing;

  const apps = db.state.apps || [];
  if (apps.length < 10) return db.state.dailyCollections[0] || null;

  const yesterdayIds = new Set((db.state.dailyCollections[0]?.appIds) || []);
  const fresh = apps.filter((a) => !yesterdayIds.has(a.id));
  const pool = [...fresh, ...apps.filter((a) => yesterdayIds.has(a.id))];
  const unique10 = [];
  const seen = new Set();
  for (const a of pool) {
    if (!seen.has(a.id)) {
      seen.add(a.id);
      unique10.push(a.id);
    }
    if (unique10.length === 10) break;
  }

  const entry = {
    date: today,
    title: `Daily 10 — ${today} Radar Drop`,
    publishedAt: new Date().toISOString(),
    timezone,
    appIds: unique10
  };
  db.state.dailyCollections.unshift(entry);
  db.persist();
  return entry;
}
