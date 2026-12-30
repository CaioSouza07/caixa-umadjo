export default function PasswordRules({ id, rules }) {
  return (
    <ul id={id} className="m-0 flex list-none flex-col gap-1 p-0">
      {rules.map(({ id: ruleId, label, met }) => (
        <li
          key={ruleId}
          className={`flex items-center gap-2 text-[13px] leading-5 ${met ? 'text-ink' : 'text-ink-muted'}`}
        >
          <span
            aria-hidden="true"
            className={`w-4 shrink-0 text-center font-bold ${met ? 'text-success' : 'text-ink-muted'}`}
          >
            {met ? '✓' : '•'}
          </span>
          <span>
            {label}
            <span className="sr-only">{met ? ' (cumprida)' : ' (pendente)'}</span>
          </span>
        </li>
      ))}
    </ul>
  )
}
