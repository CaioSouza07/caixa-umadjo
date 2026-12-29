import Logo from '../../components/brand/Logo.jsx'
import UserMenu from './UserMenu.jsx'

export default function AppHeader() {
  return (
    <header className="flex items-center justify-between gap-3 print:hidden">
      <div className="flex items-center gap-2.5">
        <Logo />
        <span className="text-lg font-bold tracking-tight">Caixa UMADJO</span>
      </div>
      <UserMenu />
    </header>
  )
}
