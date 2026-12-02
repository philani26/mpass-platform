import {Option, ResourceConfig} from '../shared/resource';

const CHANNELS: Option[] = [
  {value: 'EMAIL', label: 'E-mail'}, {value: 'SMS', label: 'SMS'}, {value: 'PUSH', label: 'App push'}, {value: 'WHATSAPP', label: 'WhatsApp'},
];

/** Console modules driven by the generic list / form screens. */
export const RESOURCES: Record<string, ResourceConfig> = {
  companies: {
    path: 'companies', title: 'Companies', singular: 'company', subtitle: 'Organisations that own mini apps.',
    listRoute: '/companies', detailRoute: '/company', searchPlaceholder: 'Search name or registration',
    columns: [{key: 'logo', label: '', type: 'image'}, {key: 'name', label: 'Name'}, {key: 'registration', label: 'Registration'}],
    fields: [
      {key: 'logo', label: 'Logo', type: 'image', col: 12},
      {key: 'name', label: 'Name', type: 'text', required: true},
      {key: 'registration', label: 'Registration number', type: 'text', placeholder: '2024/123456/07'},
    ],
  },

  users: {
    path: 'users', title: 'Users', singular: 'user', subtitle: 'Accounts that can sign in to the console.',
    listRoute: '/users', detailRoute: '/user', searchPlaceholder: 'Search name, e-mail or number',
    columns: [{key: 'profilePicture', label: '', type: 'image'}, {key: 'firstName', label: 'First name'}, {key: 'lastName', label: 'Surname'},
      {key: 'email', label: 'Email'}, {key: 'role', label: 'Role', type: 'badge'}, {key: 'companyName', label: 'Company'},
      {key: 'active', label: 'Active', type: 'bool'}],
    filters: [{key: 'companyId', label: 'Company', optionsFrom: {path: 'companies', labelKey: 'name'}}],
    defaults: {role: 'DEVELOPER', active: true},
    fields: [
      {key: 'profilePicture', label: 'Profile picture', type: 'image', col: 12},
      {key: 'firstName', label: 'First name', type: 'text', required: true},
      {key: 'lastName', label: 'Surname', type: 'text', required: true},
      {key: 'email', label: 'Email', type: 'email', required: true},
      {key: 'contactNumber', label: 'Contact number', type: 'tel', required: true},
      {key: 'role', label: 'Role', type: 'select', required: true, options: [{value: 'DEVELOPER', label: 'Developer'}, {value: 'ADMIN', label: 'Administrator'}]},
      {key: 'companyId', label: 'Company', type: 'select', optionsFrom: {path: 'companies', labelKey: 'name', emptyLabel: 'No company'}},
      {key: 'password', label: 'Password', type: 'password', required: true, only: 'create',
        hint: 'At least 8 characters with an upper-case letter, a lower-case letter and a number.'},
      {key: 'password', label: 'New password', type: 'password', only: 'edit', hint: 'Leave blank to keep the current password.'},
      {key: 'active', label: 'Active (can sign in)', type: 'checkbox'},
    ],
  },

  miniApps: {
    path: 'mini-apps', title: 'Mini apps', singular: 'mini app', subtitle: 'The catalogue of mini apps the super app can run.',
    listRoute: '/mini-apps', detailRoute: '/mini-app', searchPlaceholder: 'Search mini apps', writers: 'all',
    columns: [{key: 'logo', label: '', type: 'image'}, {key: 'name', label: 'Name'}, {key: 'companyName', label: 'Company'},
      {key: 'latestVersion', label: 'Latest version'}, {key: 'createdAt', label: 'Created', type: 'date'}],
    filters: [{key: 'company', label: 'Company', optionsFrom: {path: 'companies', labelKey: 'name'}}],
    fields: [
      {key: 'logo', label: 'Logo', type: 'image', col: 12},
      {key: 'name', label: 'Name', type: 'text', required: true},
      {key: 'contactNumber', label: 'Contact number', type: 'tel'},
      {key: 'companyId', label: 'Company', type: 'select', adminOnly: true, optionsFrom: {path: 'companies', labelKey: 'name', emptyLabel: 'No company'}},
      {key: 'description', label: 'Description', type: 'textarea', col: 12},
      {key: 'repositoryUrl', label: 'Repository URL', type: 'url', placeholder: 'https://github.com/org/mini-app.git'},
      {key: 'branch', label: 'Branch', type: 'text', placeholder: 'main'},
      {key: 'installCommand', label: 'Install command', type: 'text', placeholder: 'npm ci'},
      {key: 'buildCommand', label: 'Build command', type: 'text', placeholder: 'npm run build'},
      {key: 'outputDir', label: 'Output directory', type: 'text', placeholder: 'dist'},
      {key: 'accessToken', label: 'Repository access token', type: 'password', hint: 'Only needed for private repositories. Stored and never shown again; leave blank to keep the current one.'},
      {key: 'clearAccessToken', label: 'Remove the stored access token', type: 'checkbox', only: 'edit'},
    ],
  },

  templates: {
    path: 'templates', title: 'Templates', singular: 'template', subtitle: 'Notification texts. Use {{placeholders}} such as {{firstName}}.',
    listRoute: '/templates', detailRoute: '/template', searchPlaceholder: 'Search templates',
    columns: [{key: 'name', label: 'Name'}, {key: 'type', label: 'Type', type: 'badge'}, {key: 'subject', label: 'Subject'},
      {key: 'required', label: 'Required', type: 'bool'}],
    defaults: {type: 'EMAIL', required: false},
    fields: [
      {key: 'name', label: 'Name', type: 'text', required: true, hint: 'Platform templates: password-reset, welcome, version-published.'},
      {key: 'type', label: 'Type', type: 'select', required: true, options: CHANNELS},
      {key: 'subject', label: 'Subject', type: 'text', col: 12},
      {key: 'content', label: 'Content', type: 'textarea', required: true, col: 12},
      {key: 'required', label: 'Required by the platform (cannot be deleted)', type: 'checkbox', col: 12},
    ],
  },

  messages: {
    path: 'messages', title: 'Messages', singular: 'message', subtitle: 'Broadcasts to users by e-mail, SMS, push or WhatsApp.',
    listRoute: '/messages', detailRoute: '/message', searchPlaceholder: 'Search messages',
    columns: [{key: 'title', label: 'Title'}, {key: 'channel', label: 'Channel', type: 'badge'}, {key: 'status', label: 'Status', type: 'badge'},
      {key: 'recipients', label: 'Recipients'}, {key: 'sentAt', label: 'Sent', type: 'datetime'}],
    defaults: {channel: 'EMAIL'},
    locked: m => m['status'] === 'SENT',
    actions: [{label: 'Send now', action: 'send', icon: 'bi-send', tone: 'success', when: m => m['status'] === 'DRAFT',
      confirm: 'Send this message to its whole audience now?', done: 'Message sent'}],
    fields: [
      {key: 'title', label: 'Title', type: 'text', required: true},
      {key: 'channel', label: 'Channel', type: 'select', required: true, options: CHANNELS},
      {key: 'companyId', label: 'Audience: company', type: 'select', optionsFrom: {path: 'companies', labelKey: 'name', emptyLabel: 'Everyone'}},
      {key: 'miniAppId', label: 'Audience: mini app (its company)', type: 'select', optionsFrom: {path: 'mini-apps', labelKey: 'name', emptyLabel: 'None'}},
      {key: 'content', label: 'Content', type: 'textarea', required: true, col: 12},
    ],
  },

  holidays: {
    path: 'holidays', title: 'Holidays', singular: 'holiday', subtitle: 'Public holidays shown in the super app.',
    listRoute: '/holidays', detailRoute: '/holiday', searchPlaceholder: 'Search holidays',
    columns: [{key: 'name', label: 'Name'}, {key: 'date', label: 'Date', type: 'date'}, {key: 'recurring', label: 'Every year', type: 'bool'}],
    defaults: {recurring: true},
    fields: [
      {key: 'name', label: 'Name', type: 'text', required: true},
      {key: 'date', label: 'Date', type: 'date', required: true},
      {key: 'recurring', label: 'Repeats every year', type: 'checkbox'},
    ],
  },

  socialMediaPlatforms: {
    path: 'social-medias', title: 'Social media platforms', singular: 'platform', subtitle: 'Channels the platform posts to.',
    listRoute: '/social-media-platforms', detailRoute: '/social-media-platform', searchPlaceholder: 'Search platforms',
    columns: [{key: 'name', label: 'Name'}, {key: 'url', label: 'URL'}],
    fields: [
      {key: 'name', label: 'Name', type: 'text', required: true},
      {key: 'url', label: 'Profile URL', type: 'url'},
    ],
  },

  socialMediaPosts: {
    path: 'social-media-posts', title: 'Posts', singular: 'post', subtitle: 'Posts per social media platform.',
    listRoute: '/posts', detailRoute: '/post', searchPlaceholder: 'Search posts',
    columns: [{key: 'title', label: 'Title'}, {key: 'platformName', label: 'Platform'}, {key: 'status', label: 'Status', type: 'badge'},
      {key: 'scheduledAt', label: 'Scheduled', type: 'datetime'}, {key: 'publishedAt', label: 'Published', type: 'datetime'}],
    filters: [{key: 'platformId', label: 'Platform', optionsFrom: {path: 'social-medias', labelKey: 'name'}}],
    locked: p => p['status'] === 'PUBLISHED',
    actions: [{label: 'Mark published', action: 'publish', icon: 'bi-megaphone', tone: 'success', when: p => p['status'] !== 'PUBLISHED', done: 'Post marked as published'}],
    fields: [
      {key: 'platformId', label: 'Platform', type: 'select', required: true, optionsFrom: {path: 'social-medias', labelKey: 'name'}},
      {key: 'title', label: 'Title', type: 'text', required: true},
      {key: 'imageUrl', label: 'Image URL', type: 'url'},
      {key: 'linkUrl', label: 'Link URL', type: 'url'},
      {key: 'scheduledAt', label: 'Schedule for', type: 'datetime', hint: 'Leave empty to keep it as a draft.'},
      {key: 'content', label: 'Content', type: 'textarea', required: true, col: 12},
    ],
  },
};
