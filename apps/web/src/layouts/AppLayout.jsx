import { Outlet } from 'react-router'
import ToastProvider from '../components/ui/toast/ToastProvider.jsx'
import CanteenDialogsProvider from '../features/cantina/context/CanteenDialogsProvider.jsx'
import PeriodProvider from '../features/period/context/PeriodProvider.jsx'
import TransactionDetailsProvider from '../features/transactions/context/TransactionDetailsProvider.jsx'
import TransactionFormProvider from '../features/transactions/context/TransactionFormProvider.jsx'
import TransactionsProvider from '../features/transactions/context/TransactionsProvider.jsx'
import AppHeader from './app/AppHeader.jsx'
import MainNav from './app/MainNav.jsx'

export default function AppLayout() {
  return (
    <ToastProvider>
      <TransactionsProvider>
        <PeriodProvider>
          <TransactionFormProvider>
            <TransactionDetailsProvider>
              <CanteenDialogsProvider>
              <div className="box-border min-h-screen bg-frame pb-[calc(104px+env(safe-area-inset-bottom))] desktop:h-screen desktop:overflow-hidden desktop:bg-page desktop:p-3 print:h-auto print:min-h-0 print:overflow-visible print:bg-card print:p-0">
                <div className="box-border flex flex-col gap-4 bg-frame p-4 desktop:h-full desktop:rounded-card desktop:px-5 print:h-auto print:rounded-none print:bg-card print:p-0">
                  <AppHeader />
                  <div className="flex flex-col gap-4 desktop:min-h-0 desktop:flex-1 desktop:flex-row print:block">
                    <MainNav />
                    <main
                      tabIndex={-1}
                      className="flex min-w-0 outline-none flex-1 flex-col gap-4 desktop:min-h-0 desktop:overflow-x-hidden desktop:overflow-y-auto desktop:pr-1 print:block print:overflow-visible print:p-0"
                    >
                      <Outlet />
                    </main>
                  </div>
                </div>
              </div>
              </CanteenDialogsProvider>
            </TransactionDetailsProvider>
          </TransactionFormProvider>
        </PeriodProvider>
      </TransactionsProvider>
    </ToastProvider>
  )
}
