import assert from "node:assert/strict";
import test from "node:test";
import { parseOptions } from "../public/options.js";
import { patchManifest } from "./patch.js";

const sample = `<manifest package="com.example.demo"><application android:label="Demo">
  <activity android:name=".Main" android:label="Demo">
    <intent-filter>
      <action android:name="android.intent.action.MAIN"/>
      <category android:name="android.intent.category.LAUNCHER"/>
    </intent-filter>
  </activity>
</application></manifest>`;

test("Lab defaults and validation for JSON and multipart options", () => {
  assert.equal(parseOptions(undefined, true).suffix, ".patched");
  assert.equal(parseOptions("{}", true).retentionMs, 600000);
  for (const suffix of ["", "a", ".2", ".a..b", ".bad-", ".a b", "." + "a".repeat(48)]) {
    assert.throws(() => parseOptions({ suffix }, true), { status: 400 });
  }
  for (const value of ["{", "null", { retentionMs: 1 }, { lifecycle: "bad" }, { debug: "false" }])
    assert.throws(() => parseOptions(value), { status: 400 });
});

test("navigation writes only runtime options, labels and custom installation identity", () => {
  const { xml, packageName } = patchManifest(sample, "navigation", ".patchedv2", false, {
    label: 'A & "B"', debug: true, chargingOnly: true, retentionMs: 30000,
  });
  assert.equal(packageName, "com.example.demo.patchedv2");
  assert.ok(xml.includes(packageName + ".shizuku"));
  assert.ok(xml.includes('android:debuggable="true"'));
  assert.equal(xml.split('android:label="A &amp; &quot;B&quot;"').length, 3);
  const raw = xml.match(/android:name="com\.automaker\.nav\.OPTIONS" android:value="([^"]+)"/)[1];
  const config = JSON.parse(raw.replaceAll("&quot;", '"'));
  assert.equal(config.retentionMs, 30000);
  assert.equal(config.chargingOnly, true);
  assert.equal(config.label, undefined);
  assert.equal(config.resume, true);
});

test("game conversions keep navigation metadata out and debugging opt-in", () => {
  const { xml } = patchManifest(sample, "game", ".custom");
  assert.ok(xml.includes("com.example.demo.custom"));
  assert.doesNotMatch(xml, /nav\.OPTIONS|debuggable/);
});
