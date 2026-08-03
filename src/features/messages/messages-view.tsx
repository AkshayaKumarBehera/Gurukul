"use client";

import { useState } from "react";
import { useForm } from "react-hook-form";
import { ArrowLeft, PaperPlaneTilt } from "@phosphor-icons/react";
import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { cn } from "@/lib/utils";
import { conversations as initialConversations } from "@/data/conversations";
import type { Conversation } from "@/types";

function timeAgo(iso: string) {
  const diffMs = Date.now() - new Date(iso).getTime();
  const hours = Math.round(diffMs / 3_600_000);
  if (hours < 1) return "just now";
  if (hours < 24) return `${hours}h`;
  return `${Math.round(hours / 24)}d`;
}

export function MessagesView() {
  const [conversations, setConversations] = useState<Conversation[]>(initialConversations);
  const [activeId, setActiveId] = useState<string | null>(null);
  const active = conversations.find((c) => c.id === activeId) ?? null;

  const { register, handleSubmit, reset } = useForm<{ body: string }>({ defaultValues: { body: "" } });

  function onSend(values: { body: string }) {
    if (!active || !values.body.trim()) return;
    setConversations((prev) =>
      prev.map((c) =>
        c.id === active.id
          ? {
              ...c,
              lastMessagePreview: values.body,
              lastMessageAt: new Date().toISOString(),
              messages: [
                ...c.messages,
                { id: `local-${Date.now()}`, sender: "me", body: values.body, sentAt: new Date().toISOString() },
              ],
            }
          : c
      )
    );
    reset();
  }

  return (
    <div className="mx-auto flex h-[calc(100vh-4rem)] max-w-5xl">
      <aside
        className={cn(
          "w-full flex-col border-r border-border md:flex md:w-80 md:shrink-0",
          active ? "hidden md:flex" : "flex"
        )}
      >
        {conversations.map((c) => (
          <button
            key={c.id}
            onClick={() => setActiveId(c.id)}
            className={cn(
              "flex items-start gap-3 border-b border-border p-4 text-left transition-colors hover:bg-muted/50",
              activeId === c.id && "bg-muted"
            )}
          >
            <Avatar className="size-9 shrink-0">
              <AvatarFallback className="bg-brand-soft text-xs font-semibold text-brand">
                {c.institution.logoInitial}
              </AvatarFallback>
            </Avatar>
            <div className="min-w-0 flex-1">
              <div className="flex items-center justify-between gap-2">
                <p className="truncate text-sm font-semibold">{c.institution.displayName}</p>
                <span className="shrink-0 text-xs text-muted-foreground">{timeAgo(c.lastMessageAt)}</span>
              </div>
              <p className="truncate text-sm text-muted-foreground">{c.lastMessagePreview}</p>
            </div>
            {c.unreadCount > 0 && <span className="mt-1 size-2 shrink-0 rounded-full bg-primary" />}
          </button>
        ))}
      </aside>

      <section className={cn("flex-1 flex-col", active ? "flex" : "hidden md:flex")}>
        {active ? (
          <>
            <div className="flex items-center gap-2 border-b border-border p-4">
              <Button
                variant="ghost"
                size="icon"
                className="md:hidden"
                aria-label="Back to conversations"
                onClick={() => setActiveId(null)}
              >
                <ArrowLeft size={18} />
              </Button>
              <p className="font-serif font-semibold">{active.institution.displayName}</p>
            </div>
            <div className="flex-1 space-y-3 overflow-y-auto p-4">
              {active.messages.map((m) => (
                <div key={m.id} className={cn("flex", m.sender === "me" ? "justify-end" : "justify-start")}>
                  <div
                    className={cn(
                      "max-w-[75%] rounded-lg px-3 py-2 text-sm",
                      m.sender === "me" ? "bg-brand-soft text-foreground" : "bg-muted text-foreground"
                    )}
                  >
                    {m.body}
                  </div>
                </div>
              ))}
            </div>
            <form onSubmit={handleSubmit(onSend)} className="flex gap-2 border-t border-border p-3">
              <label htmlFor="message-input" className="sr-only">
                Type a message
              </label>
              <Input id="message-input" placeholder="Type a message…" {...register("body")} />
              <Button type="submit" size="icon" aria-label="Send message">
                <PaperPlaneTilt size={18} />
              </Button>
            </form>
          </>
        ) : (
          <div className="flex flex-1 items-center justify-center text-sm text-muted-foreground">
            Select a conversation
          </div>
        )}
      </section>
    </div>
  );
}
