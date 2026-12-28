import { ApiStatus } from "@/features/status/api-status";
import styles from "./page.module.css";

export default function HomePage() {
  return (
    <main className={styles.page}>
      <h1 className={styles.title}>Athena</h1>
      <ApiStatus />
    </main>
  );
}
