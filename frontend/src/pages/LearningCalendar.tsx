import { useEffect, useRef } from 'react'
import type { KeyboardEvent } from 'react'
import type { LearningHistory } from '../api/learning'
import { getLearningCalendar } from '../presentation/learningCalendar'

interface LearningCalendarProps {
    history: LearningHistory
    selectedDate: string | null
    onSelectDate: (date: string) => void
    onYearChange: (year: number) => void
}

export default function LearningCalendar({ history, selectedDate, onSelectDate, onYearChange }: LearningCalendarProps) {
    const currentYear = Number(history.learningDate.slice(0, 4))
    const calendarScroll = useRef<HTMLDivElement>(null)
    const focusDay = useRef<HTMLButtonElement>(null)
    const attemptedDates = new Set(history.attemptedDates)
    const calendar = getLearningCalendar(history.year, history.learningDate)
    const completedDays = new Set(history.days.map(day => day.learningDate))
    const weeks = calendar.length / 7
    const monthLabels = Array.from({ length: weeks }, (_, week) => {
        const days = calendar.slice(week * 7, week * 7 + 7)
        const firstOfMonth = days.find(day => day?.date.endsWith('-01'))
        return firstOfMonth ? `${Number(firstOfMonth.date.slice(5, 7))}월` : ''
    })

    // 날짜를 선택하기 전에도 키보드와 가로 스크롤의 시작 위치를 유지
    let focusDate = selectedDate ?? history.learningDate
    if (!selectedDate && history.year !== currentYear) {
        const lastDates = [history.days[0]?.learningDate, history.attemptedDates[0]].filter(Boolean)
        focusDate = lastDates.sort().at(-1) ?? `${String(history.year).padStart(4, '0')}-01-01`
    }

    useEffect(() => {
        const container = calendarScroll.current
        const day = focusDay.current
        if (container && day) {
            container.scrollLeft = day.offsetLeft - container.clientWidth / 2
        }
    }, [])

    // 월요일부터 세로로 나열된 날짜를 방향키로 이동하고 Enter 또는 Space로 선택
    function moveDayFocus(event: KeyboardEvent<HTMLButtonElement>, index: number) {
        const offsets: Record<string, number> = { ArrowUp: -1, ArrowDown: 1, ArrowLeft: -7, ArrowRight: 7 }
        const offset = offsets[event.key]
        if (!offset) {
            return
        }

        event.preventDefault()
        const target = event.currentTarget.parentElement?.children[index + offset]
        if (target instanceof HTMLButtonElement) {
            target.focus()
        }
    }

    return (
        <section className="panel learning-history">
            <h2>학습 기록</h2>
            <div className="learning-year">
                <button className="secondary-button" aria-label="이전 연도" disabled={history.year <= 1} onClick={() => onYearChange(history.year - 1)}>←</button>
                <strong>{history.year}년</strong>
                <button className="secondary-button" aria-label="다음 연도" disabled={history.year >= currentYear} onClick={() => onYearChange(history.year + 1)}>→</button>
            </div>
            <div ref={calendarScroll} className="learning-calendar-scroll">
                <div className="learning-calendar" style={{ gridTemplateColumns: `repeat(${weeks}, 14px)` }}>
                    <div className="learning-months">
                        {monthLabels.map((label, index) => <span key={index}>{label}</span>)}
                    </div>
                    <div className="learning-days">
                        {calendar.map((day, index) => {
                            if (!day) {
                                return <span key={`padding-${index}`} className="learning-day is-padding" />
                            }
                            if (day.future) {
                                return <span key={day.date} className="learning-day is-future" title={`${day.date} 학습 예정`} />
                            }

                            let status = '미제출'
                            let className = 'learning-day'
                            if (completedDays.has(day.date)) {
                                status = '완료'
                                className += ' is-completed'
                            } else if (attemptedDates.has(day.date)) {
                                status = '미해결'
                                className += ' is-attempted'
                            }
                            const label = `${day.date} ${status}`
                            return (
                                <button
                                    key={day.date}
                                    ref={focusDate === day.date ? focusDay : null}
                                    tabIndex={focusDate === day.date ? 0 : -1}
                                    className={className}
                                    title={label}
                                    aria-label={label}
                                    aria-pressed={selectedDate === day.date}
                                    onKeyDown={event => moveDayFocus(event, index)}
                                    onClick={() => onSelectDate(day.date)}
                                />
                            )
                        })}
                    </div>
                </div>
            </div>
            <div className="learning-legend">
                <span className="learning-day" /> 미제출
                <span className="learning-day is-attempted" /> 미해결
                <span className="learning-day is-completed" /> 완료
            </div>
        </section>
    )
}
