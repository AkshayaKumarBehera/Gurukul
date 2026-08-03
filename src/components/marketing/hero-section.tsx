"use client";

import Link from "next/link";
import { motion, useReducedMotion } from "framer-motion";
import { Button } from "@/components/ui/button";
import { fadeUp, staggerContainer } from "@/lib/motion";

export function HeroSection() {
  const reduceMotion = useReducedMotion();
  const initial = reduceMotion ? "visible" : "hidden";

  return (
    <section className="mx-auto grid max-w-[1200px] gap-10 px-6 py-16 md:grid-cols-2 md:items-center md:py-24">
      <motion.div
        initial={initial}
        animate="visible"
        variants={staggerContainer}
        className="flex flex-col items-start gap-6"
      >
        <motion.span
          variants={fadeUp}
          className="inline-flex items-center rounded-full bg-brand-soft px-3 py-1 font-mono text-xs font-semibold uppercase tracking-wide text-brand"
        >
          Built exclusively for education
        </motion.span>
        <motion.h1 variants={fadeUp} className="text-4xl font-bold leading-tight md:text-5xl">
          Find your next classroom
        </motion.h1>
        <motion.p variants={fadeUp} className="max-w-md text-lg text-muted-foreground">
          Gurukul matches verified educators and campus staff with schools, colleges,
          and universities — AI-ranked, credential-checked, and hired in weeks, not
          months.
        </motion.p>
        <motion.div variants={fadeUp} className="flex flex-wrap gap-3">
          <Button size="lg" nativeButton={false} render={<Link href="/signup">Request a demo</Link>} />
          <Button
            size="lg"
            variant="outline"
            nativeButton={false}
            render={<Link href="/jobs">Browse open roles</Link>}
          />
        </motion.div>
      </motion.div>

      <motion.div
        initial={reduceMotion ? { opacity: 1 } : { opacity: 0, y: 16 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.4, delay: 0.15 }}
        className="relative aspect-[4/3] overflow-hidden rounded-lg border border-border bg-muted"
        aria-hidden="true"
      >
        <div className="absolute inset-6 rounded-md border border-dashed border-border/80 bg-card" />
      </motion.div>
    </section>
  );
}
