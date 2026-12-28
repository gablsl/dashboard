/** Sends a form to the API. Returns null when it worked, or the reason why it did not. */
export async function send(url: string, body: object, unreachable: string): Promise<string | null> {
  try {
    const response = await fetch(url, {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify(body),
    });
    if (response.ok) return null;
    if (response.status >= 500) return unreachable;
    const problem: { detail?: string } = await response.json();
    return problem.detail ?? unreachable;
  } catch {
    return unreachable;
  }
}
