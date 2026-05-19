
import React from 'react';
/* Fix: Use BrowserRouter for standard web routing */
import { BrowserRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AuthProvider } from './auth/AuthProvider';

import { useMeetings } from './hooks/useMeetings';
import { useMeetingProcess } from './hooks/useMeetingProcess';
import { AppRoutes } from './routes/AppRoutes';

const queryClient = new QueryClient();

const App: React.FC = () => {
  const { meetings } = useMeetings();
  const {
    draftMeeting,
    processingStep,
    asyncJobId,
    handleRecordingComplete,
    handleFileSelect,
    handleUpdateDraft,
    startAsyncProcessing,
    setDraftMeeting,
  } = useMeetingProcess();

  return (
    <AuthProvider>
        <AppRoutes
            meetings={meetings}
            draftMeeting={draftMeeting}
            processingStep={processingStep}
            onFileSelect={handleFileSelect}
            onRecordingComplete={handleRecordingComplete}
            onUpdateDraft={handleUpdateDraft}
            onSetDraftMeeting={setDraftMeeting}
            onStartAsyncProcessing={startAsyncProcessing}
            asyncJobId={asyncJobId}
        />
    </AuthProvider>
  );
};

export default function Root() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <App />
      </BrowserRouter>
    </QueryClientProvider>
  );
}
