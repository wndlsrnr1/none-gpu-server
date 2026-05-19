import {
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis
} from "recharts";
import type { ReactElement, ReactNode } from "react";
import type { TooltipContentProps, TooltipValueType } from "recharts";

export interface AdminTrendPoint {
  date: string;
  value: number;
}

interface AdminTrendLineChartProps {
  title: string;
  summary: string;
  points: Array<AdminTrendPoint>;
  valueFormatter: (value: number) => string;
  emptyMessage: string;
  tone: "blue" | "green";
  testId: string;
}

interface AxisTickProps {
  x: number | string;
  y: number | string;
  payload: {
    value: number | string;
  };
}

const CHART_HEIGHT = 220;
const SMALL_TICK_MAX = 8;

function toCoordinate(value: number | string | undefined): number {
  return typeof value === "number" ? value : Number(value ?? 0);
}

function toTooltipNumber(value: unknown): number {
  if (Array.isArray(value)) {
    return Number(value[0] ?? 0);
  }

  return Number(value ?? 0);
}

function calculateMaxY(points: Array<AdminTrendPoint>): number {
  const maxValue = Math.max(...points.map((point: AdminTrendPoint): number => point.value), 0);

  return Math.max(1, Math.ceil(maxValue));
}

function createYAxisTicks(maxY: number): Array<number> {
  if (maxY <= SMALL_TICK_MAX) {
    return Array.from({ length: maxY + 1 }, (_: unknown, index: number): number => index);
  }

  const quarterTicks: Array<number> = [0, 0.25, 0.5, 0.75, 1]
    .map((ratio: number): number => Math.ceil(maxY * ratio));

  return Array.from(new Set(quarterTicks));
}

function formatDateLabel(date: string): string {
  const [, month, day] = date.split("-");

  return month && day ? `${month}.${day}` : date;
}

function selectVisibleDateTicks(points: Array<AdminTrendPoint>): Array<string> {
  if (points.length <= 7) {
    return points.map((point: AdminTrendPoint): string => point.date);
  }

  return points
    .filter((point: AdminTrendPoint, index: number): boolean => (
      index === 0 || index === points.length - 1 || (index % 7 === 0 && index < points.length - 2)
    ))
    .map((point: AdminTrendPoint): string => point.date);
}

function renderYAxisTick({ x, y, payload }: AxisTickProps): ReactElement {
  return (
    <text
      x={toCoordinate(x)}
      y={toCoordinate(y)}
      dy={4}
      textAnchor="end"
      data-testid="admin-trend-chart-y-tick"
      className="dashboard-chart-y-tick"
    >
      {payload.value}
    </text>
  );
}

interface TrendTooltipProps extends TooltipContentProps<TooltipValueType, string | number> {
  valueFormatter: (value: number) => string;
  tone: "blue" | "green";
}

function TrendTooltip({ active, label, payload, valueFormatter, tone }: TrendTooltipProps): ReactElement | null {
  if (!active || payload.length === 0) {
    return null;
  }

  const value: number = toTooltipNumber(payload[0]?.value);

  return (
    <div className="dashboard-chart-tooltip" data-tone={tone}>
      <p className="dashboard-chart-tooltip-date">{formatDateLabel(String(label ?? ""))}</p>
      <p className="dashboard-chart-tooltip-value">value : {valueFormatter(value)}</p>
    </div>
  );
}

export function AdminTrendLineChart({
  title,
  summary,
  points,
  valueFormatter,
  emptyMessage,
  tone,
  testId
}: AdminTrendLineChartProps): JSX.Element {
  const maxY: number = calculateMaxY(points);
  const yAxisTicks: Array<number> = createYAxisTicks(maxY);
  const xAxisTicks: Array<string> = selectVisibleDateTicks(points);
  const lineColor: string = tone === "green" ? "var(--color-success)" : "var(--color-primary)";

  return (
    <article className="content-card dashboard-trend-card" data-testid={testId}>
      <div className="dashboard-section-header">
        <div>
          <h2>{title}</h2>
          <p>{summary}</p>
        </div>
      </div>
      <div className="dashboard-chart-frame">
        {points.length === 0 ? (
          <p className="dashboard-empty-line">{emptyMessage}</p>
        ) : (
          <ResponsiveContainer width="100%" height={CHART_HEIGHT}>
            <LineChart data={points} margin={{ top: 34, right: 44, bottom: 18, left: 4 }}>
              <CartesianGrid stroke="var(--color-chart-grid)" strokeDasharray="0" />
              <XAxis
                dataKey="date"
                ticks={xAxisTicks}
                interval={0}
                tickFormatter={formatDateLabel}
                tickLine={false}
                axisLine={{ stroke: "var(--color-chart-axis)" }}
                minTickGap={18}
                tickMargin={8}
                height={40}
                fontSize={11}
              />
              <YAxis
                type="number"
                domain={[0, maxY]}
                ticks={yAxisTicks}
                allowDecimals={false}
                tick={renderYAxisTick}
                tickLine={false}
                axisLine={{ stroke: "var(--color-chart-axis)" }}
                width={42}
              />
              <Tooltip
                content={(tooltipProps: TooltipContentProps<TooltipValueType, string | number>): ReactNode => (
                  <TrendTooltip {...tooltipProps} valueFormatter={valueFormatter} tone={tone} />
                )}
                cursor={{ stroke: "var(--color-chart-cursor)", strokeWidth: 1 }}
              />
              <Line
                type="monotone"
                dataKey="value"
                stroke={lineColor}
                strokeWidth={3}
                dot={{ r: 4, strokeWidth: 2, fill: "#ffffff", stroke: lineColor }}
                activeDot={{ r: 6 }}
                isAnimationActive={false}
              />
            </LineChart>
          </ResponsiveContainer>
        )}
      </div>
    </article>
  );
}
