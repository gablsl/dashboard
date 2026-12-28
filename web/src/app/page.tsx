import { redirect } from "next/navigation";
import { ApiStatus } from "@/features/status/api-status";
import { readSetupOpen } from "@/server/api";
import styles from "./page.module.css";

export default async function HomePage() {
  // A new installation starts with the sign-up. If the API is down, this page says so.
  if (await readSetupOpen()) redirect("/setup");

  return (
    <main className={styles.page}>
      <h1 className={styles.title}>Athena</h1>
      <ApiStatus />
    </main>
  );
}
