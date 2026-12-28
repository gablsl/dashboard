import { LogoutButton } from "@/features/auth/logout-button";
import { ApiStatus } from "@/features/status/api-status";
import { requirePage } from "@/server/api";
import styles from "./page.module.css";

export default async function HomePage() {
  const visitor = await requirePage("/");

  return (
    <main className={styles.page}>
      <h1 className={styles.title}>Athena</h1>
      <ApiStatus />
      {visitor === "logged-in" && <LogoutButton />}
    </main>
  );
}
