import { test, expect } from "@playwright/test";
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const currentFilePath = fileURLToPath(import.meta.url);
const reactRoot = join(dirname(currentFilePath), "..");

const readSource = (relativePath: string): string =>
  readFileSync(join(reactRoot, relativePath), "utf8");

test("@meeting-edit-focus row keys must be value-independent", async () => {
  const editorSource = readSource("pages/meeting/components/MeetingEditor.tsx");

  expect(editorSource).not.toContain(
    "const normalized = value.trim() || \"__empty__\";",
  );
  expect(editorSource).not.toContain(
    "key: `${prefix}-${normalized}-${nextCount}`",
  );
});

test("@meeting-edit-focus row keys must be stable by index", async () => {
  const editorSource = readSource("pages/meeting/components/MeetingEditor.tsx");

  expect(editorSource).toContain("key: `${prefix}-${index}`");
});
