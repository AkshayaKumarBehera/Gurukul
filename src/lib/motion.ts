import type { Variants } from "framer-motion";

/**
 * Motion tokens from the Figma Design Specification (Prompt 8):
 * fast=150ms, base=250ms, slow=400ms, standard easing.
 * Framer Motion's `useReducedMotion` (used at the call site) collapses
 * these to instant transitions — the tokens themselves stay constant.
 */
export const motionDuration = {
  fast: 0.15,
  base: 0.25,
  slow: 0.4,
} as const;

export const easeStandard = [0.4, 0, 0.2, 1] as const;

export const fadeUp: Variants = {
  hidden: { opacity: 0, y: 12 },
  visible: {
    opacity: 1,
    y: 0,
    transition: { duration: motionDuration.base, ease: easeStandard },
  },
};

export const staggerContainer: Variants = {
  hidden: {},
  visible: {
    transition: { staggerChildren: 0.04, delayChildren: 0.05 },
  },
};

export const fadeIn: Variants = {
  hidden: { opacity: 0 },
  visible: { opacity: 1, transition: { duration: motionDuration.base } },
};
