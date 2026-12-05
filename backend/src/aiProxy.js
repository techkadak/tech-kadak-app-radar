export async function fetchAvailableModels({ providerType, baseUrl, apiKey }) {
  const cleanBase = (baseUrl || "").replace(/\/+$/, "");
  if (!cleanBase || !apiKey) throw new Error("API Base URL and API Key are required to fetch models.");

  if (providerType === "gemini") {
    const url = `${cleanBase}/models?key=${encodeURIComponent(apiKey)}`;
    const res = await fetch(url, { signal: AbortSignal.timeout(15000) });
    if (!res.ok) throw new Error(`Gemini models endpoint returned HTTP ${res.status}`);
    const data = await res.json();
    return (data.models || [])
      .map((m) => (m.name || "").replace(/^models\//, ""))
      .filter((n) => n.includes("gemini"));
  }

  const res = await fetch(`${cleanBase}/models`, {
    headers: { Authorization: `Bearer ${apiKey}` },
    signal: AbortSignal.timeout(15000)
  });
  if (!res.ok) throw new Error(`Provider /models endpoint returned HTTP ${res.status}`);
  const data = await res.json();
  return (data.data || []).map((m) => m.id).filter(Boolean).slice(0, 40);
}

export async function testAiConnection({ providerType, baseUrl, apiKey, modelName }) {
  const cleanBase = (baseUrl || "").replace(/\/+$/, "");
  if (!cleanBase || !apiKey || !modelName) {
    throw new Error("Base URL, API Key, and Model Name are required to test connection.");
  }

  if (providerType === "gemini") {
    const url = `${cleanBase}/models/${encodeURIComponent(modelName)}:generateContent?key=${encodeURIComponent(apiKey)}`;
    const res = await fetch(url, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        contents: [{ parts: [{ text: "Reply with the single word OK." }] }],
        generationConfig: { maxOutputTokens: 16, temperature: 0 }
      }),
      signal: AbortSignal.timeout(20000)
    });
    if (!res.ok) throw new Error(`Gemini returned HTTP ${res.status}`);
    return `Connected to Gemini model ${modelName}`;
  }

  const res = await fetch(`${cleanBase}/chat/completions`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${apiKey}`
    },
    body: JSON.stringify({
      model: modelName,
      messages: [{ role: "user", content: "Reply with the single word OK." }],
      max_tokens: 16,
      temperature: 0
    }),
    signal: AbortSignal.timeout(20000)
  });
  if (!res.ok) throw new Error(`Provider returned HTTP ${res.status}`);
  return `Connected to ${modelName}`;
}

export async function runAiCatalogRecommendation({ config, apiKey, query, apps }) {
  const catalogSummary = apps.map((a) => ({
    id: a.id,
    name: a.name,
    category: a.category,
    offline: !!a.isOfflineCapable,
    minSdk: a.minAndroidSdk,
    source: a.sourceType,
    stars: a.githubStars,
    desc: a.shortDescription
  }));

  const prompt = [
    config.systemPrompt || "Recommend ONLY verified apps from the catalog JSON below.",
    'Return strict JSON: {"summary":"short helpful overview","recommendations":[{"appId":"exact_id","reason":"concise verified reason","matchScore":90}]}',
    `User Query: ${query}`,
    `Catalog JSON: ${JSON.stringify(catalogSummary)}`
  ].join("\n\n");

  const cleanBase = (config.baseUrl || "").replace(/\/+$/, "");
  let rawText = "";

  if (config.providerType === "gemini") {
    const url = `${cleanBase}/models/${encodeURIComponent(config.modelName)}:generateContent?key=${encodeURIComponent(apiKey)}`;
    const res = await fetch(url, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        contents: [{ parts: [{ text: prompt }] }],
        generationConfig: {
          temperature: Number(config.temperature ?? 0.4),
          maxOutputTokens: Number(config.maxTokens ?? 700),
          responseMimeType: "application/json"
        }
      }),
      signal: AbortSignal.timeout(25000)
    });
    if (!res.ok) throw new Error(`Gemini HTTP ${res.status}`);
    const data = await res.json();
    rawText = data?.candidates?.[0]?.content?.parts?.[0]?.text || "";
  } else {
    const res = await fetch(`${cleanBase}/chat/completions`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${apiKey}`
      },
      body: JSON.stringify({
        model: config.modelName,
        temperature: Number(config.temperature ?? 0.4),
        max_tokens: Number(config.maxTokens ?? 700),
        messages: [{ role: "user", content: prompt }]
      }),
      signal: AbortSignal.timeout(25000)
    });
    if (!res.ok) throw new Error(`AI provider HTTP ${res.status}`);
    const data = await res.json();
    rawText = data?.choices?.[0]?.message?.content || "";
  }

  const start = rawText.indexOf("{");
  const end = rawText.lastIndexOf("}");
  if (start === -1 || end === -1) throw new Error("AI response did not contain JSON");
  const parsed = JSON.parse(rawText.slice(start, end + 1));
  const validIds = new Set(apps.map((a) => a.id));
  const recs = (parsed.recommendations || []).filter((r) => validIds.has(r.appId)).slice(0, 6);
  if (recs.length === 0) throw new Error("AI returned no valid catalog app IDs");
  return {
    mode: "backend_ai",
    summary: parsed.summary || "AI recommendations from verified catalog.",
    recommendations: recs
  };
}
