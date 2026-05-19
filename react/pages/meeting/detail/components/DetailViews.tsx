
import React from 'react';
import { Card } from '../../../../components/Components';
import { TranscriptSegment } from '../../../../types';

/**
 * Local Component: Segmented Control for tabs
 */
interface TabControlProps {
  activeTab: 'summary' | 'transcript';
  onTabChange: (tab: 'summary' | 'transcript') => void;
}

export const TabControl: React.FC<TabControlProps> = ({ activeTab, onTabChange }) => {
  return (
    <div className="flex bg-gray-200/80 p-1 rounded-[14px] mb-8 relative">
      <div 
        className={`absolute top-1 bottom-1 w-[calc(50%-4px)] bg-white rounded-[10px] shadow-sm transition-all duration-300 ease-spring ${activeTab === 'transcript' ? 'translate-x-[calc(100%+4px)]' : 'translate-x-0'}`}
      ></div>
      <button 
        onClick={() => onTabChange('summary')}
        className={`flex-1 py-1.5 text-[13px] font-semibold rounded-[10px] transition-all relative z-10 ${activeTab === 'summary' ? 'text-gray-900' : 'text-gray-500'}`}
      >
        Summary
      </button>
      <button 
        onClick={() => onTabChange('transcript')}
        className={`flex-1 py-1.5 text-[13px] font-semibold rounded-[10px] transition-all relative z-10 ${activeTab === 'transcript' ? 'text-gray-900' : 'text-gray-500'}`}
      >
        Transcript
      </button>
    </div>
  );
};

/**
 * Local Component: Markdown Summary Viewer
 */
export const SummaryView: React.FC<{ content: string }> = ({ content }) => {
  return (
    <div className="animate-enter">
      <Card className="bg-white min-h-[500px] border-0 shadow-ios-lg">
        <div className="text-[15px] text-gray-900 leading-loose whitespace-pre-wrap break-words">
          {content}
        </div>
      </Card>
    </div>
  );
};

/**
 * Local Component: Chat-style Transcript Viewer
 */
export const TranscriptView: React.FC<{ transcript: TranscriptSegment[] }> = ({ transcript }) => {
  return (
    <div className="space-y-6 animate-enter">
      {transcript.map((t, i) => (
        <div key={i} className={`flex gap-4 ${t.speaker === 'user' ? 'flex-row-reverse' : ''}`}>
          <div className={`w-10 h-10 rounded-full flex items-center justify-center text-xs font-bold shrink-0 shadow-sm ${t.speaker === 'user' ? 'bg-brand-500 text-white' : 'bg-gray-700 text-white'}`}>
             {t.speaker === 'user' ? 'Me' : 'AI'}
          </div>
          <div className={`flex-1 max-w-[85%] ${t.speaker === 'user' ? 'text-right' : 'text-left'}`}>
             <div className={`inline-block p-4 rounded-[20px] shadow-sm text-[15px] leading-relaxed ${
               t.speaker === 'user' 
                 ? 'bg-brand-500 text-white rounded-tr-none' 
                 : 'bg-white text-gray-900 rounded-tl-none border border-gray-100'
             }`}>
               {t.text}
             </div>
             <div className="text-[10px] text-gray-400 mt-1.5 px-2 font-medium">
               {new Date(t.timestamp).toLocaleTimeString([], {hour: '2-digit', minute:'2-digit'})}
             </div>
          </div>
        </div>
      ))}
    </div>
  );
};
