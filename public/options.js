export const durations = [0, 1500, 30000, 60000, 300000, 600000, 900000, 1800000];
export const defaults = {
  retentionMs: 600000, resume: true, keepAwake: true, dim: true, chargingOnly: false,
  verbose: false, lifecycleLog: false, displayLog: false,
  lifecycle: "AUTO", suffix: ".patched", label: "", debug: false,
};

export function parseOptions(raw, rename) {
  const invalid = message => { throw Object.assign(new Error(message), { status: 400 }); };
  if (typeof raw === "string") {
    try { raw = JSON.parse(raw); } catch { invalid("Invalid conversion settings."); }
  }
  if (raw === undefined) raw = {};
  if (!raw || typeof raw !== "object" || Array.isArray(raw)) invalid("Invalid conversion settings.");
  const options = { ...defaults };
  for (const key of Object.keys(defaults)) {
    if (!Object.hasOwn(raw, key)) continue;
    if (typeof raw[key] !== typeof defaults[key]) invalid("Invalid setting for " + key);
    options[key] = raw[key];
  }
  options.label = options.label.trim();
  options.suffix = options.suffix.trim();
  if (rename && (options.suffix.length > 48 || !/^(\.[A-Za-z][A-Za-z0-9_]*)+$/.test(options.suffix)))
    invalid("Start each suffix segment with a dot and a letter, for example .patchedv2");
  if (options.label.length > 64 || /[\x00-\x1f\x7f-\x9f]/.test(options.label)) invalid("Use an app name of up to 64 characters.");
  if (!durations.includes(options.retentionMs)) invalid("Choose a valid session timeout.");
  if (!["AUTO","ON","OFF"].includes(options.lifecycle)) invalid("Choose a valid lifecycle mode.");
  return options;
}
