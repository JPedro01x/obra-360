import React from 'react';
import './brand-mark.css';

type BrandMarkProps = {
  className?: string;
};

/** Reuses the house mark from the application favicon across branded screens. */
export function BrandMark({ className = '' }: BrandMarkProps) {
  return (
    <img
      src="/favicon.svg"
      className={`obra360-brand-mark ${className}`.trim()}
      alt=""
      aria-hidden="true"
      draggable={false}
    />
  );
}
