/** Configuration for the generic list and form screens. One config per API resource. */

export interface Option {
  value: string | number | boolean | null;
  label: string;
}

export interface Column {
  key: string;
  label: string;
  type?: 'text' | 'date' | 'datetime' | 'badge' | 'bool' | 'image';
}

export interface Field {
  key: string;
  label: string;
  type: 'text' | 'email' | 'tel' | 'url' | 'password' | 'textarea' | 'date' | 'datetime' | 'select' | 'checkbox' | 'image';
  required?: boolean;
  placeholder?: string;
  hint?: string;
  /** Bootstrap grid width (1-12) on medium screens and up. */
  col?: number;
  options?: Option[];
  /** Options loaded from a list endpoint: value = item.id, label = item[labelKey]. */
  optionsFrom?: {path: string; labelKey: string; emptyLabel?: string};
  /** Only on create, or only on edit. */
  only?: 'create' | 'edit';
  /** Only for administrators. */
  adminOnly?: boolean;
  /** Row/record is read-only for this field (shown disabled). */
  readonly?: boolean;
}

/** A button on the form that calls POST {path}/{id}/{action}. */
export interface RecordAction {
  label: string;
  action: string;
  icon: string;
  tone?: 'primary' | 'success' | 'danger' | 'outline-secondary';
  /** Shown only when this returns true for the loaded record. */
  when?: (record: Record<string, unknown>) => boolean;
  confirm?: string;
  /** Toast after it succeeds, e.g. "Message sent". */
  done: string;
}

export interface ResourceConfig {
  /** API path, e.g. "companies". */
  path: string;
  title: string;
  singular: string;
  subtitle?: string;
  /** Console route of the list, e.g. "/companies"; records open at {detailRoute}/{id}. */
  listRoute: string;
  detailRoute: string;
  columns: Column[];
  fields: Field[];
  searchPlaceholder?: string;
  /** Extra list filters shown as selects next to the search box. */
  filters?: {key: string; label: string; options?: Option[]; optionsFrom?: Field['optionsFrom']}[];
  /** Who may create/edit/delete: "admin" (default) or "all" signed-in users. */
  writers?: 'admin' | 'all';
  /** Records whose form is read-only (e.g. a sent message). */
  locked?: (record: Record<string, unknown>) => boolean;
  actions?: RecordAction[];
  /** Initial values for a new record. */
  defaults?: Record<string, unknown>;
  canDelete?: boolean;
}
