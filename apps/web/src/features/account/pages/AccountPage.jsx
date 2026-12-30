import { useEffect } from 'react'
import { useLocation } from 'react-router'
import Breadcrumb from '../../../components/ui/Breadcrumb.jsx'
import PasswordCard from '../components/PasswordCard.jsx'
import ProfileCard from '../components/ProfileCard.jsx'

const BREADCRUMB = [{ label: 'Dashboard', to: '/' }]

export default function AccountPage() {
  const { state, key } = useLocation()
  const focusMain = Boolean(state?.focusMain)

  useEffect(() => {
    if (focusMain) document.querySelector('main')?.focus()
  }, [focusMain, key])

  return (
    <div className="flex flex-col gap-4">
      <Breadcrumb items={BREADCRUMB}>
        <h1 className="m-0 text-2xl leading-[30px] font-bold">Minha conta</h1>
      </Breadcrumb>
      <div className="grid gap-4 desktop:grid-cols-2 desktop:items-start">
        <ProfileCard />
        <PasswordCard />
      </div>
    </div>
  )
}
