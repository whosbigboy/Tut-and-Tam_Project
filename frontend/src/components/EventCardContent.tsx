import { useLayoutEffect, useRef, useState, type CSSProperties, type ReactNode } from "react";

/**
 * Содержимое карточки мероприятия на «Карте приключений»:
 * заголовок и описание обрезаются по строкам, а если текст не помещается,
 * показывается кнопка «Показать полностью» (открывает модальное окно).
 */
export function EventCardContent({
  header,
  title,
  description,
  titleClass,
  descClass,
  onOpen,
  children,
}: {
  header?: ReactNode;
  title: string;
  description?: string | null;
  titleClass: string;
  descClass: string;
  onOpen: () => void;
  children?: ReactNode;
}) {
  const titleRef = useRef<HTMLParagraphElement>(null);
  const descRef = useRef<HTMLParagraphElement>(null);
  const [overflow, setOverflow] = useState(false);

  useLayoutEffect(() => {
    const elements = [titleRef.current, descRef.current].filter(
      (element): element is HTMLParagraphElement => element !== null,
    );
    const measure = () => {
      setOverflow(elements.some((element) => element.scrollHeight > element.clientHeight + 1));
    };
    measure();
    if (typeof ResizeObserver === "undefined") {
      window.addEventListener("resize", measure);
      return () => window.removeEventListener("resize", measure);
    }
    const observer = new ResizeObserver(measure);
    elements.forEach((element) => observer.observe(element));
    window.addEventListener("resize", measure);
    return () => {
      observer.disconnect();
      window.removeEventListener("resize", measure);
    };
  }, [title, description]);

  const clamp = (lines: number): CSSProperties => ({
    display: "-webkit-box",
    WebkitLineClamp: lines,
    WebkitBoxOrient: "vertical",
    overflow: "hidden",
  });

  return (
    <>
      {header}
      <p ref={titleRef} className={titleClass} style={clamp(2)} title={title}>
        {title}
      </p>
      {children}
      {description && (
        <p ref={descRef} className={descClass} style={clamp(3)}>
          {description}
        </p>
      )}
      {overflow && (
        <button
          type="button"
          className="btn btn--ghost btn--sm timeline__more"
          onClick={onOpen}
          aria-label={`Показать полный текст: ${title}`}
        >
          Показать полностью
        </button>
      )}
    </>
  );
}
