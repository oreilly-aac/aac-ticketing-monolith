/** Inline status line for a tab: an error (red) or a confirmation (green). */
export default function Notice({ notice }) {
  if (!notice) return null;
  return (
    <p className={notice.kind === 'error' ? 'notice error' : 'notice ok'} role="status">
      {notice.text}
    </p>
  );
}
