import React, { useEffect, useMemo, useRef } from 'react';
import { WLKStreamLine } from '../../services/sttService';

interface ChatMessageListProps {
  messages: WLKStreamLine[];
  bufferText?: string;
}

interface MessageGroup {
  speaker: number;
  texts: string[];
}

export const ChatMessageList: React.FC<ChatMessageListProps> = ({ messages, bufferText }) => {
  const scrollRef = useRef<HTMLDivElement>(null);

  const groupedMessages = useMemo(() => {
    const groups: MessageGroup[] = [];
    messages.forEach((msg) => {
      if (msg.speaker === -2) return;

      const lastGroup = groups[groups.length - 1];
      if (lastGroup && lastGroup.speaker === msg.speaker) {
        lastGroup.texts.push(msg.text);
      } else {
        groups.push({ speaker: msg.speaker, texts: [msg.text] });
      }
    });
    return groups;
  }, [messages]);

  useEffect(() => {
    if (scrollRef.current) {
      scrollRef.current.scrollTo({
        top: scrollRef.current.scrollHeight,
        behavior: 'smooth'
      });
    }
  }, [groupedMessages, bufferText]);

  return (
    <div 
      ref={scrollRef} 
      className="flex flex-col gap-4 overflow-y-auto w-full h-full px-4 pb-4 no-scrollbar scroll-smooth"
    >
      {groupedMessages.map((group, groupIdx) => (
        <div key={`group-${groupIdx}`} className="flex flex-col items-start max-w-[85%] animate-enter">
          <span className="text-xs text-gray-500 mb-1 ml-2 font-medium">Speaker {group.speaker}</span>
          <div className="bg-[#A8D8FF] rounded-[18px] rounded-tl-[4px] p-4 text-gray-800 shadow-sm break-words w-full">
            {group.texts.map((text, textIdx) => (
              <p key={`text-${groupIdx}-${textIdx}`} className="leading-relaxed mb-2 last:mb-0 text-[16px]">
                {text}
              </p>
            ))}
          </div>
        </div>
      ))}

      {bufferText && (
        <div className="flex flex-col items-start max-w-[85%] animate-pulse opacity-90">
          <p className="text-brand-300/90 italic font-medium leading-relaxed text-[16px] px-4">
            {bufferText}
          </p>
        </div>
      )}
      
      <div className="h-4 shrink-0" />
    </div>
  );
};
