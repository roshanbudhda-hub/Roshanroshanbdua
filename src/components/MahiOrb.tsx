import { motion } from 'motion/react';

interface MahiOrbProps {
  size?: number;
  active?: boolean;
}

export function MahiOrb({ size = 40, active = false }: MahiOrbProps) {
  return (
    <div
      className="relative flex items-center justify-center shrink-0"
      style={{ width: size, height: size }}
      aria-hidden="true"
    >
      <motion.div
        animate={
          active
            ? { scale: [0.9, 1.1, 0.9], opacity: [0.55, 0.92, 0.55] }
            : { scale: [0.96, 1.03, 0.96], opacity: [0.38, 0.58, 0.38] }
        }
        transition={{ duration: active ? 1.3 : 3.0, repeat: Infinity, ease: 'easeInOut' }}
        className="absolute inset-0 rounded-full bg-gradient-to-tr from-violet-600/50 via-blue-500/45 to-cyan-400/45 blur-md"
      />
      <motion.svg
        viewBox="0 0 64 64"
        className="relative w-full h-full"
        animate={{ rotate: active ? 360 : 0 }}
        transition={
          active
            ? { duration: 4.5, repeat: Infinity, ease: 'linear' }
            : { duration: 0.4 }
        }
      >
        <defs>
          <linearGradient id="mahiOrbGrad" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#39FF14" />
            <stop offset="35%" stopColor="#22D3EE" />
            <stop offset="70%" stopColor="#3B82F6" />
            <stop offset="100%" stopColor="#8B5CF6" />
          </linearGradient>
        </defs>
        <circle
          cx="32"
          cy="32"
          r="27"
          fill="none"
          stroke="url(#mahiOrbGrad)"
          strokeWidth="2.4"
          strokeDasharray="105 42"
          strokeLinecap="round"
        />
        <polygon
          points="32,12 49,22 49,42 32,52 15,42 15,22"
          fill="#070B18"
          stroke="#22D3EE"
          strokeWidth="1.8"
        />
        <path
          d="M24 39 L24 25 L32 33 L40 25 L40 39"
          fill="none"
          stroke="#F8FAFC"
          strokeWidth="2.6"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      </motion.svg>
    </div>
  );
}
